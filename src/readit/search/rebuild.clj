(ns readit.search.rebuild
  "Fills a new index from Postgres, then points the alias to it. Decision 0011
  explains how the lock keeps posts from being lost."
  (:require [clojure.tools.logging :as log]
            [next.jdbc :as jdbc]
            [readit.content :as content]
            [readit.db :as db]
            [readit.outbox :as outbox]
            [readit.search.elastic :as elastic]
            [readit.search.index :as index]
            [readit.search.lock :as lock]))

(def ^:private batch-size 100)

(defn- copy-posts!
  "Returns the ids of posts that couldn't be written. Throws if `stop?` says to stop."
  [tx elastic index-name stop?]
  (loop [last-id 0
         failed []]
    (when (stop?)
      (throw (ex-info "The rebuild was told to stop" {})))
    (let [posts (content/posts-after tx last-id batch-size)]
      (if (empty? posts)
        failed
        (recur (:id (last posts))
               (into failed (index/save-posts! elastic index-name posts)))))))

(defn- delete-previous! [elastic]
  (try
    (index/delete-unused! elastic)
    ;; The new index is in use, so this rebuild worked
    (catch Exception e
      (log/warn "The next rebuild will delete the old search index:" (elastic/reason e)))))

(defn- fill-and-switch!
  "`tx` holds the lock alone. `db` is for changes that must be saved at once."
  [db tx elastic topic stop?]
  (index/delete-unused! elastic)
  (let [index-name (index/create! elastic)
        failed (copy-posts! tx elastic index-name stop?)]
    (index/refresh! elastic index-name)
    (outbox/add! db topic failed)
    ;; Fails if the connection was lost, and the lock with it
    (db/query-one tx {:select [1]})
    (index/switch-alias! elastic index-name)
    (delete-previous! elastic)))

(defn rebuild!
  "Waits for running workers, then rebuilds."
  [db elastic topic]
  (jdbc/with-transaction+options [tx db]
    (lock/wait-alone! tx)
    (fill-and-switch! db tx elastic topic (constantly false))))

(defn rebuild-if-missing!
  "For workers. Returns false if someone else is writing or rebuilding."
  [db elastic topic stop?]
  (jdbc/with-transaction+options [tx db]
    (boolean
     (when (lock/try-alone! tx)
       ;; Another worker may have just finished a rebuild
       (when-not (index/alias-exists? elastic)
         (log/info "There is no search index. Building it from Postgres")
         (fill-and-switch! db tx elastic topic stop?)
         (log/info "The search index is ready"))
       true))))
