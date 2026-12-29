(ns readit.main
  "Starts Readit."
  (:gen-class)
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.tools.logging :as log]
            [integrant.core :as ig]
            [readit.comments :as comments]
            [readit.db :as db]
            [readit.search :as search]
            [readit.test-data :as test-data]
            [readit.voting :as voting]
            [readit.web.app :as app]
            [ring.adapter.jetty :as jetty]))

(defn version
  "The version the build put in the JAR, or \"dev\" outside one."
  []
  (if-let [file (io/resource "readit-version.txt")]
    (str/trim (slurp file))
    "dev"))

(defn env [variable default]
  (or (System/getenv variable) default))

(defn config
  "The parts of the system. `ig/ref` says which part needs which, and Integrant
  starts them in that order."
  []
  {::pool {:url (env "DATABASE_URL"
                     "jdbc:postgresql://127.0.0.1:5433/readit?user=readit&password=readit")}
   ::elastic {:url (env "ELASTICSEARCH_URL" "http://127.0.0.1:9200")
              ;; Each database needs its own
              :alias (env "SEARCH_INDEX" "readit")}
   ::search-worker {:pool (ig/ref ::pool)
                    :elastic (ig/ref ::elastic)
                    :waits {}}
   ::app {:pool (ig/ref ::pool)
          :elastic (ig/ref ::elastic)
          :secure-cookies? (= "true" (env "SECURE_COOKIES" "false"))
          :version (version)}
   ::server {:app (ig/ref ::app)
             :port (parse-long (env "PORT" "8080"))}})

(defmethod ig/init-key ::pool [_ {:keys [url]}]
  (doto (db/connect url) db/migrate!))

(defmethod ig/halt-key! ::pool [_ pool]
  (db/disconnect! pool))

(defmethod ig/init-key ::elastic [_ options]
  (search/connect options))

(defmethod ig/halt-key! ::elastic [_ elastic]
  (search/disconnect! elastic))

(defmethod ig/init-key ::search-worker [_ {:keys [pool elastic waits]}]
  (search/start-worker! (db/with-options pool) elastic waits))

(defmethod ig/halt-key! ::search-worker [_ worker]
  (search/stop-worker! worker))

(defmethod ig/init-key ::app [_ {:keys [pool] :as options}]
  (app/app (assoc options :db (db/with-options pool))))

(defmethod ig/init-key ::server [_ {:keys [app port]}]
  (jetty/run-jetty app {:port port :join? false :send-server-version? false}))

(defmethod ig/halt-key! ::server [_ server]
  (.stop server))

(defn recount!
  "Corrects the totals we store. Each step is a transaction of its own, so it never
  holds up votes and comments at the same time. Returns how many were wrong."
  [db]
  {:post-scores (voting/recount! db)
   :comment-scores (voting/recount-comments! db)
   :comment-counts (comments/recount! db)})

(defn recount-scores! []
  (let [system (ig/init (config) [::pool])
        {:keys [post-scores comment-scores comment-counts]}
        (recount! (db/with-options (::pool system)))]
    (println "Corrected" post-scores "post scores," comment-scores "comment scores and"
             comment-counts "comment counts")
    (ig/halt! system)))

(defn rebuild-search!
  "Makes the search index again from the posts in Postgres."
  []
  (let [system (ig/init (config) [::pool ::elastic])]
    (try
      (search/rebuild! (db/with-options (::pool system)) (::elastic system))
      (println "Search is up to date")
      (finally (ig/halt! system)))))

(defn times
  "How many times the usual amount to add: a whole number from 1 to 100. Returns nil
  for anything else."
  [text]
  (let [number (parse-long (or text "1"))]
    (when (and number (<= 1 number 100))
      number)))

(defn describe-added [{:keys [people posts votes comments comment-votes] :as added}]
  (if added
    (format "Added %d people, %d posts, %d votes, %d comments and %d votes on comments"
            people posts votes comments comment-votes)
    "The test data is already there. Nothing was added."))

(defn add-test-data!
  "Fills the site with made-up people, posts, votes and comments."
  [times]
  (let [system (ig/init (config) [::pool])]
    (try
      (println (describe-added (test-data/add! (db/with-options (::pool system)) times)))
      (finally (ig/halt! system)))))

(defn- stop-with-error [& message]
  (apply println message)
  (System/exit 1))

(defn start! []
  (let [system (ig/init (config))]
    (.addShutdownHook (Runtime/getRuntime) (Thread. #(ig/halt! system)))
    (log/info "Readit" (version) "is listening on port"
              (get-in (config) [::server :port]))))

(defn -main [& [command amount]]
  (case command
    nil (start!)
    "recount-scores" (recount-scores!)
    "rebuild-search" (rebuild-search!)
    "add-test-data" (if-let [times (times amount)]
                      (add-test-data! times)
                      (stop-with-error "Give a whole number from 1 to 100, not" amount))
    (stop-with-error "Unknown command:" command)))
