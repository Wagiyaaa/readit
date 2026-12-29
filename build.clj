(ns build
  "Builds the app into one runnable file.
  Run with: clojure -T:build jar"
  (:require [clojure.tools.build.api :as b]))

(def classes "target/classes")
(def jar-file "target/readit.jar")

(defn- git-version []
  (str (b/git-process {:git-args "rev-parse --short HEAD"})
       (when (b/git-process {:git-args "status --porcelain"}) "-dirty")))

(defn- build-web-page
  "Vite writes to target/site/public. Needs `npm ci` in web/ first."
  []
  (let [{:keys [exit]} (b/process {:command-args ["npm" "run" "build"] :dir "web"})]
    (when-not (zero? exit)
      (throw (ex-info "Building the web page failed" {:exit exit})))))

(defn jar
  "`version` defaults to the current commit, plus -dirty if it has changes."
  [{:keys [version]}]
  (let [basis (b/create-basis {:project "deps.edn"})
        version (str (or version (git-version)))]
    (b/delete {:path "target"})
    (build-web-page)
    (b/copy-dir {:src-dirs ["src" "resources" "target/site"] :target-dir classes})
    (b/write-file {:path (str classes "/readit-version.txt") :string version})
    ;; Deploys read this file to know which version they are shipping
    (b/write-file {:path "target/version.txt" :string version})
    (b/compile-clj {:basis basis :class-dir classes :ns-compile '[readit.main]})
    (b/uber {:basis basis :class-dir classes :uber-file jar-file :main 'readit.main})
    (println "Built" jar-file version)))
