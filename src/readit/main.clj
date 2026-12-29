(ns readit.main
  "Starts Readit."
  (:gen-class)
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.tools.logging :as log]
            [integrant.core :as ig]
            [readit.db :as db]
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
   ::app {:pool (ig/ref ::pool)
          :secure-cookies? (= "true" (env "SECURE_COOKIES" "false"))
          :version (version)}
   ::server {:app (ig/ref ::app)
             :port (parse-long (env "PORT" "8080"))}})

(defmethod ig/init-key ::pool [_ {:keys [url]}]
  (doto (db/connect url) db/migrate!))

(defmethod ig/halt-key! ::pool [_ pool]
  (db/disconnect! pool))

(defmethod ig/init-key ::app [_ {:keys [pool] :as options}]
  (app/app (assoc options :db (db/with-options pool))))

(defmethod ig/init-key ::server [_ {:keys [app port]}]
  (jetty/run-jetty app {:port port :join? false :send-server-version? false}))

(defmethod ig/halt-key! ::server [_ server]
  (.stop server))

(defn recount-scores!
  "Corrects scores that don't match the votes."
  []
  (let [system (ig/init (config) [::pool])]
    (println "Corrected" (voting/recount! (db/with-options (::pool system))) "scores")
    (ig/halt! system)))

(defn start! []
  (let [system (ig/init (config))]
    (.addShutdownHook (Runtime/getRuntime) (Thread. #(ig/halt! system)))
    (log/info "Readit" (version) "is listening on port"
              (get-in (config) [::server :port]))))

(defn -main [& [command]]
  (case command
    nil (start!)
    "recount-scores" (recount-scores!)
    (do (println "Unknown command:" command)
        (System/exit 1))))
