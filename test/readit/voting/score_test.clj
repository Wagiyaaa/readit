(ns readit.voting.score-test
  (:require [readit.voting.score :refer [score]]
            [clojure.test :refer [deftest is testing]]))

(def plus-votes [{:user "ana" :direction :up}
                 {:user "ben" :direction :up}
                 {:user "cat" :direction :down}])

(def neg-votes [{:user "ana" :direction :up}
                {:user "ben" :direction :down}
                {:user "cat" :direction :down}])

(def empty-votes [])

(deftest zero-votes
  (testing "no votes present"
    (is (= 0 (score empty-votes)))))

(deftest positive-votes
  (testing "positive votes"
    (is (= 1 (score plus-votes)))))

(deftest negative-votes
  (testing "negative votes"
    (is (= -1 (score neg-votes)))))