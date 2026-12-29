(ns readit.voting-test
  "See docs/checklists/voting.md for what these protect."
  (:require [clojure.test :refer [are deftest is testing use-fixtures]]
            [readit.content :as content]
            [readit.db :as db]
            [readit.test-db :as test-db]
            [readit.test-http :refer [code cookie create-post get-feed send-request
                                      sign-up vote]]
            [readit.voting :as voting]
            [readit.voting.score :as score]))

(use-fixtures :each test-db/empty-tables)

(defn at-once
  "Runs every function at the same moment and returns their results."
  [functions]
  (let [start (promise)
        results (mapv (fn [f] (future @start (f))) functions)]
    (deliver start true)
    (mapv deref results)))

(defn add-users!
  "Faster than signing up, which hashes a password. Returns the new ids."
  [n]
  (map :id (db/query (test-db/connection)
                     {:insert-into :users
                      :values (for [_ (range n)]
                                {:username (str (random-uuid)) :password-hash "none"})
                      :returning [:id]})))

(defn add-post!
  ([] (add-post! "2026-01-01T12:00:00Z"))
  ([created-at]
   (let [[author] (add-users! 1)]
     (:id (db/query-one (test-db/connection)
                        {:insert-into :posts
                         :values [{:community-id 1 :author-id author :title "Post" :body ""
                                   :created-at [:cast created-at :timestamptz]}]
                         :returning [:id]})))))

(defn vote! [user-id post-id direction]
  (voting/vote! (test-db/connection)
                {:user-id user-id :post-id post-id :direction direction}))

(defn stored-score [post-id]
  (:score (content/get-post (test-db/connection) post-id)))

(defn stored-votes [post-id]
  (->> (db/query (test-db/connection)
                 {:select [:direction] :from [:votes] :where [:= :post-id post-id]})
       (keep (comp {1 {:direction :up} -1 {:direction :down}} :direction))))

(deftest changing-a-vote
  (let [session (cookie (sign-up "ana"))]
    (create-post session "Hello")
    (are [direction expected] (= [200 {:score expected :my-vote direction}]
                                 ((juxt :status :body) (vote session 1 direction)))
      "up" 1
      "up" 1 ; sent twice
      "down" -1
      "down" -1
      "none" 0
      "none" 0)))

(deftest identical-votes-at-once
  (let [post (add-post!)
        [user] (add-users! 1)]
    (at-once (repeat 20 #(vote! user post "up")))
    (is (= 1 (stored-score post)))))

(deftest many-people-at-once
  (let [post (add-post!)]
    (at-once (for [user (add-users! 20)] #(vote! user post "up")))
    (is (= 20 (stored-score post)))))

(deftest changing-votes-at-once
  (let [post (add-post!)]
    (at-once (for [user (add-users! 10)
                   n (range 30)]
               #(vote! user post (nth ["up" "down" "none"] (mod (+ user (* 7 n)) 3)))))
    (is (= (score/score (stored-votes post)) (stored-score post)))))

(deftest vote-and-score-are-saved-together
  (let [session (cookie (sign-up "ana"))]
    (create-post session "Hello")
    (with-redefs [content/change-score! (fn [& _] (throw (ex-info "Simulated failure" {})))]
      (is (= 500 (:status (vote session 1 "up")))))
    (is (empty? (stored-votes 1)))
    (is (= 0 (stored-score 1)))))

(deftest refused-votes
  (let [session (cookie (sign-up "ana"))]
    (create-post session "Hello")
    (are [expected response] (= expected (code response))
      [401 "not-logged-in"] (vote nil 1 "up")
      [404 "not-found"] (vote session 999 "up")
      [404 "not-found"] (vote session "abc" "up")
      [422 "invalid"] (vote session 1 "sideways")
      [422 "invalid"] (send-request :put "/api/posts/1/vote" {:cookie session :json {}}))
    (is (empty? (db/query (test-db/connection) {:select [:*] :from [:votes]})))
    (is (= 0 (stored-score 1)))))

(deftest seeing-your-own-vote
  (let [ana (cookie (sign-up "ana"))
        ben (cookie (sign-up "ben"))
        my-votes (fn [cookie]
                   [(:my-vote (:body (send-request :get "/api/posts/1" {:cookie cookie})))
                    (map :my-vote (:posts (:body (send-request :get "/api/feed"
                                                               {:cookie cookie}))))])]
    (create-post ana "Hello")
    (vote ana 1 "up")
    (vote ben 1 "down")
    (is (= ["up" ["up"]] (my-votes ana)))
    (is (= ["down" ["down"]] (my-votes ben)))
    (is (= ["none" ["none"]] (my-votes nil)))
    (vote ana 1 "none")
    (is (= ["none" ["none"]] (my-votes ana)))))

(deftest longer-feeds-need-no-more-queries
  (let [session (cookie (sign-up "ana"))
        queries (fn []
                  (test-db/count-queries
                   #(send-request :get "/api/feed" {:cookie session})))]
    (vote! 1 (add-post!) "up")
    (let [for-one-post (queries)]
      ;; Each by a different author
      (dotimes [_ 9] (vote! 1 (add-post!) "up"))
      (is (< 3 for-one-post))
      (is (= for-one-post (queries))))))

(deftest feed-without-votes
  (let [session (cookie (sign-up "ana"))]
    (create-post session "Hello")
    (vote session 1 "up")
    (with-redefs [voting/votes-by (fn [& _] (throw (ex-info "Simulated failure" {})))]
      (let [{:keys [status body]} (send-request :get "/api/feed" {:cookie session})]
        (is (= 200 status))
        (is (= [["Hello" 1 "none"]]
               (map (juxt :title :score :my-vote) (:posts body))))))))

(deftest ten-times-the-votes-make-up-for-a-day
  (let [yesterday (add-post! "2026-01-01T12:00:00Z")
        today (add-post! "2026-01-02T12:00:00Z")
        users (add-users! 101)
        rank #(:hot-rank (content/get-post (test-db/connection) %))
        order #(map :id (:posts (:body (get-feed "sort=hot"))))]
    (run! #(vote! % today "up") (take 10 users))
    (run! #(vote! % yesterday "up") (take 100 users))
    (is (= (rank today) (rank yesterday)))
    (testing "one vote either way decides the order"
      (vote! (last users) yesterday "up")
      (is (= [yesterday today] (order)))
      (vote! (last users) yesterday "down")
      (is (= [today yesterday] (order))))))

(deftest recounting
  (let [[right wrong unvoted] (repeatedly 3 add-post!)
        [ana ben] (add-users! 2)]
    (doseq [post [right wrong]]
      (vote! ana post "up")
      (vote! ben post "up"))
    (db/query (test-db/connection)
              {:update :posts :set {:score 50} :where [:in :id [wrong unvoted]]})
    (is (= 2 (voting/recount! (test-db/connection))))
    (is (= [2 2 0] (map stored-score [right wrong unvoted])))
    (is (= 0 (voting/recount! (test-db/connection))))))
