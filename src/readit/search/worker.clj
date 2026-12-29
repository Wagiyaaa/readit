(ns readit.search.worker
  "Runs beside the app and copies saved posts to Elasticsearch."
  (:require [clojure.tools.logging :as log]
            [next.jdbc :as jdbc]
            [readit.content :as content]
            [readit.outbox :as outbox]
            [readit.search.elastic :as elastic]
            [readit.search.index :as index]
            [readit.search.lock :as lock]
            [readit.search.rebuild :as rebuild]))

(def ^:private batch-size 20)

(def default-waits
  "In milliseconds."
  {:idle 1000 ; nothing to do
   :locked 2000 ; a rebuild is running
   :fault 5000 ; Elasticsearch isn't working
   ;; One post was refused, or a rebuild failed: longer after each try
   :first-retry 5000
   :last-retry 300000
   :first-rebuild 5000
   :last-rebuild 60000})

(defn backoff
  "Doubles from `shortest` with each earlier failure, up to `longest`."
  [shortest longest failures]
  (min longest (* shortest (bit-shift-left 1 (min failures 20)))))

(defn- write-post!
  "Returns :saved, :refused if Elasticsearch won't take this post, or :fault if
  something is wrong with Elasticsearch."
  [elastic post]
  (try
    (let [status (index/save-post! elastic post)]
      (cond
        (<= 200 status 299) :saved
        (#{400 413} status) :refused
        :else :fault))
    (catch Exception e
      (log/debug e "No answer for post" (:id post))
      :fault)))

(defn- handle-row! [tx elastic waits row]
  (let [post (content/get-post tx (:subject-id row))
        result (if post (write-post! elastic post) :saved)]
    (case result
      :saved (outbox/finish! tx row)
      :refused (do (log/warn "Elasticsearch refused post" (:id post))
                   (outbox/try-later! tx row (backoff (:first-retry waits)
                                                      (:last-retry waits)
                                                      (:tries row))))
      :fault (outbox/try-later! tx row (:fault waits)))
    result))

(defn- handle-batch! [{:keys [db elastic topic waits]}]
  (jdbc/with-transaction+options [tx db]
    (if-not (lock/try-shared! tx)
      :locked
      (let [rows (outbox/take-due! tx topic batch-size)]
        (cond
          ;; `some` stops at the first fault, so the other rows wait untouched
          (some #(= :fault (handle-row! tx elastic waits %)) rows) :fault
          (= batch-size (count rows)) :more
          :else :idle)))))

(defn- rebuild! [{:keys [db elastic topic stop]}]
  (try
    (if (rebuild/rebuild-if-missing! db elastic topic #(realized? stop))
      :more
      :locked)
    (catch Exception e
      (log/warn "Couldn't build the search index:" (elastic/reason e))
      :rebuild-failed)))

(defn- one-round!
  "Returns what happened, which decides how long to wait."
  [{:keys [elastic] :as worker}]
  (try
    (if (index/alias-exists? elastic)
      (handle-batch! worker)
      (rebuild! worker))
    (catch Exception e
      (log/debug e "The search worker's round failed")
      :fault)))

(defn- waiting-time [waits result failed-rebuilds]
  (case result
    :more 0
    :rebuild-failed (backoff (:first-rebuild waits) (:last-rebuild waits)
                             (dec failed-rebuilds))
    (waits result)))

(defn- count-failed-rebuilds [failed-before result]
  (case result
    :rebuild-failed (inc failed-before)
    ;; These say nothing about whether a rebuild would work now
    (:fault :locked) failed-before
    0))

(defn- log-change
  "Says once that writing stopped working, not every few seconds."
  [previous result]
  (when (and (= :fault result) (not= :fault previous))
    (log/warn "Can't write to the search index. New posts wait in the outbox")))

(defn- run-until-stopped! [{:keys [waits stop] :as worker}]
  (loop [previous nil
         failed-rebuilds 0]
    (when-not (realized? stop)
      (let [result (one-round! worker)
            failed-rebuilds (count-failed-rebuilds failed-rebuilds result)]
        (log-change previous result)
        ;; Returns early when `stop` is delivered
        (deref stop (waiting-time waits result failed-rebuilds) nil)
        (recur result failed-rebuilds)))))

(defn start!
  "`options` has :db, :elastic, :topic and :waits. Stop it with `stop!`."
  [options]
  (let [stop (promise)
        worker (assoc options :stop stop)
        thread (Thread. #(try (run-until-stopped! worker)
                              ;; `stop!` interrupts whatever the thread is doing
                              (catch InterruptedException _ nil))
                        "search-worker")]
    (.start thread)
    {:stop stop :thread thread}))

(defn stop!
  "Gives up on a request that isn't being answered. Its row stays in the outbox."
  [{:keys [stop ^Thread thread]}]
  (deliver stop true)
  (.interrupt thread)
  (.join thread 3000))
