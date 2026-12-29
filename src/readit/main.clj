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

(defn start! []
  (let [system (ig/init (config))]
    (.addShutdownHook (Runtime/getRuntime) (Thread. #(ig/halt! system)))
    (log/info "Readit" (version) "is listening on port"
              (get-in (config) [::server :port]))))

(defn -main [& [command]]
  (case command
    nil (start!)
    "recount-scores" (recount-scores!)
    "rebuild-search" (rebuild-search!)
    (do (println "Unknown command:" command)
        (System/exit 1))))
