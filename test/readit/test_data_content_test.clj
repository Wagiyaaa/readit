(ns readit.test-data-content-test
  "Looks at what the test data command added, without changing it, so that all of these
  tests can share one full site. See docs/checklists/test-data.md."
  (:require [clojure.string :as str]
            [clojure.test :refer [are deftest is testing use-fixtures]]
            [malli.core :as malli]
            [readit.api.schemas :as schemas]
            [readit.db :as db]
            [readit.main :as main]
            [readit.test-data-test :refer [add! add-real-people! rows]]
            [readit.test-data.votes :as votes]
            [readit.test-db :as test-db]
            [readit.test-http :refer [code password send-request]]))

(use-fixtures :once
  (fn [run-tests]
    (test-db/empty-tables (fn []
                            (add-real-people!)
                            (add!)
                            (run-tests)))))

(defn made-up-people []
  (remove (comp #{"ana" "ben"} :username) (rows :users)))

(deftest nobody-can-log-in-as-them
  (doseq [username (map :username (take 3 (made-up-people)))
          attempt ["" "none" password (apply str (repeat 64 "0"))]]
    (is (= [401 "wrong-credentials"]
           (code (send-request :post "/api/session"
                               {:json {:username username :password attempt}}))))))

(deftest stored-totals-are-right
  (is (= {:post-scores 0 :comment-scores 0 :comment-counts 0}
         (main/recount! (test-db/connection)))))

(deftest one-vote-each
  (testing "in the plain data"
    (doseq [amount [0 1 100 450 10000]]
      (let [voters (map :user-id (votes/votes (range 500) amount 0.5 [:test amount]))]
        (is (= (min amount 450) (count voters)))
        (is (= voters (distinct voters))))))
  (testing "in the database"
    (are [table target] (= [[1]] (distinct (map (comp vector val)
                                                (frequencies (map (juxt target :user-id)
                                                                  (rows table))))))
      :votes :post-id
      :comment-votes :comment-id)))

(deftest times-make-sense
  (let [by-id #(into {} (map (juxt :id :created-at)) (rows %))
        posts (by-id :posts)
        comments (by-id :comments)
        joined (by-id :users)
        now (:now (db/query-one (test-db/connection) {:select [[[:now] :now]]}))
        older? #(neg? (compare %1 %2))]
    (testing "nothing is dated in the future"
      (doseq [times [posts comments joined]]
        (is (not-any? #(older? now %) (vals times)))))
    (testing "no comment is older than its post or its parent"
      (is (empty? (filter (fn [{:keys [post-id parent-id created-at]}]
                            (or (older? created-at (posts post-id))
                                (and parent-id (older? created-at (comments parent-id)))))
                          (rows :comments)))))
    (testing "nobody writes before they joined"
      (is (empty? (filter #(older? (:created-at %) (joined (:author-id %)))
                          (concat (rows :posts) (rows :comments))))))
    (testing "the posts cover the last 30 days"
      (let [days #(.toDays (java.time.Duration/between % now))]
        (is (= 29 (days (first (sort (vals posts))))))
        (is (= 0 (days (last (sort (vals posts))))))))))

(defn size [text]
  (.codePointCount ^String text 0 (count text)))

(defn longest-word [text]
  (apply max 0 (map count (str/split text #"\s+"))))

(defn depths
  "A map from each comment's id to its level. Parents have lower ids."
  [comments]
  (reduce (fn [levels {:keys [id parent-id]}]
            (assoc levels id (inc (get levels parent-id 0))))
          {}
          (sort-by :id comments)))

(deftest a-long-thread
  (let [post (first (sort-by (comp - :comment-count) (rows :posts)))
        comments (filter (comp #{(:id post)} :post-id) (rows :comments))]
    (is (= 600 (:comment-count post) (count comments)))
    (is (< 20 (apply max (vals (depths comments)))))
    (testing "Best, Top and New give different orders"
      (let [order (fn [sort]
                    (map :id (:comments (:body (send-request
                                                :get (str "/api/posts/" (:id post) "/comments")
                                                {:query (str "sort=" sort)})))))]
        (is (apply distinct? (map order ["best" "top" "new"])))))))

(deftest unusual-content
  (let [posts (rows :posts)
        comments (rows :comments)
        bodies (remove nil? (map :body comments))
        somewhere? (fn [pattern texts] (some #(re-find pattern %) texts))]
    (is (some #(= 300 (size (:title %))) posts))
    (is (some #(< 100 (longest-word (:title %))) posts))
    (is (some #(< 400 (longest-word (:body %))) posts))
    (is (some #(< 2500 (size (:body %))) posts))
    (is (some #(= "" (:body %)) posts))
    (is (<= 30 (count (filter (comp nil? :body) comments)) 150))
    (testing "in posts and in comments"
      (doseq [texts [(map :title posts) bodies]]
        (are [pattern] (somewhere? pattern texts)
          #"\p{IsHebrew}"
          #"<\w+>"
          #"🔥")))
    (testing "alphabets in titles"
      (are [pattern] (somewhere? pattern (map :title posts))
        #"\p{IsCyrillic}" #"\p{IsGreek}" #"\p{IsArabic}" #"\p{IsHan}" #"\p{IsThai}"))
    (testing "the app would have accepted all of it"
      (let [ok? #(malli/validate %1 %2)]
        (is (every? #(ok? schemas/NewUser {:username (:username %) :password password})
                    (rows :users)))
        (is (every? #(ok? schemas/NewPost (assoc (select-keys % [:title :body])
                                                 :community "baking"))
                    posts))
        (is (every? #(ok? schemas/NewComment {:body %}) bodies))))
    (testing "no {word} was left unfilled"
      (is (not (somewhere? #"\{\w+\}" (concat (map :title posts) (map :body posts) bodies)))))))
