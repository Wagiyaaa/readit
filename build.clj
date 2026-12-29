(ns build
  "Builds the app into one runnable file.
  Run with: clojure -T:build jar"
  (:require [clojure.tools.build.api :as b]))

(def classes "target/classes")
(def jar-file "target/readit.jar")

(defn- git-version []
  (str (b/git-process {:git-args "rev-parse --short HEAD"})
       (when (b/git-process {:git-args "status --porcelain"}) "-dirty")))

(defn jar
  "`version` defaults to the current commit, plus -dirty if it has changes."
  [{:keys [version]}]
  (let [basis (b/create-basis {:project "deps.edn"})
        version (str (or version (git-version)))]
    (b/delete {:path "target"})
    (b/copy-dir {:src-dirs ["src" "resources"] :target-dir classes})
    (b/write-file {:path (str classes "/readit-version.txt") :string version})
    ;; Deploys read this file to know which version they are shipping
    (b/write-file {:path "target/version.txt" :string version})
    (b/compile-clj {:basis basis :class-dir classes :ns-compile '[readit.main]})
    (b/uber {:basis basis :class-dir classes :uber-file jar-file :main 'readit.main})
    (println "Built" jar-file version)))
