(ns readit.modules-test
  "Checks the module boundaries. See decisions 0001 and 0008."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(def modules #{"identity" "communities" "content" "voting" "feed"})

(defn private-module
  "The module that `namespace` is a private part of, or nil. For example,
  readit.identity.sessions is private to identity, but readit.identity is public."
  [namespace]
  (let [[root module & private] (str/split namespace #"\.")]
    (when (and (= "readit" root) (modules module) private)
      module)))

(defn violations [namespace required]
  (for [other required
        :let [module (private-module other)]
        :when (and module (not= module (second (str/split namespace #"\."))))]
    (str namespace " uses " other ", which is private to " module)))

(defn read-namespace
  "The file's name and the namespaces it mentions in its ns form."
  [file]
  (let [[_ namespace & clauses] (read-string (slurp file))]
    [(str namespace) (->> (tree-seq coll? seq clauses)
                          (filter symbol?)
                          (map str))]))

(deftest the-check-works
  (is (seq (violations "readit.web.handlers" ["readit.identity.sessions"])))
  (is (empty? (violations "readit.web.handlers" ["readit.identity"])))
  (is (empty? (violations "readit.identity" ["readit.identity.sessions"]))))

(deftest modules-use-only-public-namespaces
  (let [files (filter #(str/ends-with? (str %) ".clj") (file-seq (io/file "src")))]
    (is (< 10 (count files)))
    (testing "in src/"
      (is (empty? (mapcat #(apply violations (read-namespace %)) files))))))

(deftest every-test-file-is-run
  ;; The test runner only looks at namespaces that end in -test
  (doseq [file (file-seq (io/file "test"))
          :when (str/ends-with? (str file) ".clj")
          :let [[namespace] (read-namespace file)]
          :when (re-find #"(?m)^\(deftest" (slurp file))]
    (is (str/ends-with? namespace "-test") (str file " is never run"))))
