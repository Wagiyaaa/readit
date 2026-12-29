(ns readit.api.schemas-test
  (:require [clojure.string :as str]
            [clojure.test :refer [are deftest is testing]]
            [malli.core :as m]
            [readit.api.schemas :as schemas]))

(def user {:username "ana" :password "correct horse"})
(def post {:community "clojure" :title "Why parentheses?"})

(deftest new-user
  (is (m/validate schemas/NewUser user))
  (testing "usernames"
    (are [valid? username]
         (= valid? (m/validate schemas/NewUser (assoc user :username username)))
      true "Ana_the-2nd"
      true (str/join (repeat 20 "a"))
      false (str/join (repeat 21 "a"))
      false "an"
      false "ana banana"
      false "ana\n"))
  (testing "passwords need 12 characters"
    (is (m/validate schemas/NewUser (assoc user :password "123456789012")))
    (is (not (m/validate schemas/NewUser (assoc user :password "12345678901"))))))

(deftest new-post
  (testing "the body is optional"
    (is (m/validate schemas/NewPost post))
    (is (m/validate schemas/NewPost (assoc post :body "Because."))))
  (testing "titles"
    (are [valid? title]
         (= valid? (m/validate schemas/NewPost (assoc post :title title)))
      true (str/join (repeat 300 "a"))
      false (str/join (repeat 301 "a"))
      false ""
      false "   "))
  (testing "a community is required"
    (is (not (m/validate schemas/NewPost (dissoc post :community))))))

(deftest feed-query
  (is (m/validate schemas/FeedQuery {}))
  (is (m/validate schemas/FeedQuery {:sort "new" :cursor "abc"}))
  (is (not (m/validate schemas/FeedQuery {:sort "best"}))))
