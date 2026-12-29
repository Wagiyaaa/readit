(ns readit.modules-test
  "Checks the module boundaries. See decisions 0001 and 0008."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(def modules #{"identity" "communities" "content" "comments" "voting" "feed" "threads"
               "outbox" "search" "test-data"})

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

(deftest every-module-is-checked
  (is (= modules
         (->> (.listFiles (io/file "src/readit"))
              (filter #(.isFile %))
              (map #(-> (.getName %) (str/replace ".clj" "") (str/replace "_" "-")))
              ;; Shared code that is not a module
              (remove #{"main" "db" "extras"})
              set))))

(def test-helpers
  "Files among the tests that hold no tests themselves."
  #{"test_db.clj" "test_http.clj" "test_elastic.clj" "e2e_server.clj" "helpers.ts" "ourServer.ts"})

(defn unexpected-files
  "The test runners skip files whose names don't end as they expect."
  [folder ending]
  (->> (file-seq (io/file folder))
       (filter #(.isFile %))
       (map #(.getName %))
       (remove test-helpers)
       (remove #(str/ends-with? % ending))))

(deftest every-test-is-run
  (is (empty? (unexpected-files "test" "_test.clj")))
  (is (empty? (unexpected-files "web/tests" ".spec.ts")))
  (testing "browser tests live in web/tests"
    (is (empty? (filter #(re-find #"\.(spec|test)\.\w+$" (str %))
                        (file-seq (io/file "web/src"))))))
  (testing "no test is expected to fail"
    (doseq [file (file-seq (io/file "web/tests")) :when (.isFile file)]
      (is (not (re-find #"\.(fail|fixme)\b" (slurp file))) (str file))))
  (testing "helpers hold no tests"
    (doseq [file (concat (file-seq (io/file "test")) (file-seq (io/file "web/tests")))
            :when (test-helpers (.getName file))]
      (is (not (re-find #"\(\S*(deftest|defspec)\s|\btest\(" (slurp file))) (str file)))))
