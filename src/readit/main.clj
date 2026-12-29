(ns readit.main
  "Starts Readit."
  (:gen-class)
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [readit.web.health :as health]
            [ring.adapter.jetty :as jetty]))

(defn version
  "The version the build put in the JAR, or \"dev\" outside one."
  []
  (if-let [file (io/resource "readit-version.txt")]
    (str/trim (slurp file))
    "dev"))

(defn -main [& _]
  (let [port (parse-long (or (System/getenv "PORT") "8080"))]
    (jetty/run-jetty (health/handler (version)) {:port port :join? false})
    (println "Readit" (version) "is listening on port" port)))
