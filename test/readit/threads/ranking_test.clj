(ns readit.threads.ranking-test
  (:require [clojure.test :refer [are deftest is testing]]
            [readit.threads.ranking :as ranking]))

(defn order
  "The ids of `comments` as `sort` puts them."
  [sort comments]
  (map :id (sort-by #(ranking/rank sort %) comments)))

(defn votes [id upvotes downvotes]
  {:id id :upvotes upvotes :downvotes downvotes})

(deftest likely-share
  (are [upvotes downvotes expected]
       (< (abs (- expected (ranking/likely-share upvotes downvotes))) 0.0005)
    5 0 0.753
    60 40 0.536
    1 0 0.378)
  (testing "without upvotes it is exactly 0"
    (is (= 0.0 (ranking/likely-share 0 0) (ranking/likely-share 0 17)))))

(deftest orders
  (let [comments [(votes 1 0 17)
                  (votes 2 60 40)
                  (votes 3 0 0)
                  (votes 4 1 0)
                  (votes 5 1 0)
                  (votes 6 0 0)
                  (votes 7 5 0)
                  (votes 8 1 100)]]
    (are [sort expected] (= expected (order sort comments) (order sort (reverse comments)))
      "best" [7 2 4 5 8 3 6 1]
      "top" [2 7 4 5 3 6 1 8]
      "new" [8 7 6 5 4 3 2 1])))
