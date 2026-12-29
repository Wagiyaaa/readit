(ns readit.comments-test
  "See docs/checklists/comments.md for what these protect."
  (:require [clojure.string :as str]
            [clojure.test :refer [are deftest is testing use-fixtures]]
            [next.jdbc :as jdbc]
            [readit.comments :as comments]
            [readit.content :as content]
            [readit.db :as db]
            [readit.identity :as identity]
            [readit.main :as main]
            [readit.test-db :as test-db :refer [add-post! add-users! at-once]]
            [readit.test-http :refer [code cookie create-post get-feed send-request sign-up
                                      vote]]
            [readit.threads.picking-test :refer [follow-everything]]
            [readit.voting :as voting]))

(use-fixtures :each test-db/empty-tables)

;; Through the API

(defn write
  ([cookie post-id text] (write cookie post-id text nil))
  ([cookie post-id text parent-id]
   (send-request :post (str "/api/posts/" post-id "/comments")
                 {:cookie cookie
                  :json (cond-> {:body text} parent-id (assoc :parent-id parent-id))})))

(defn get-comments
  ([post-id] (get-comments post-id nil))
  ([post-id query] (get-comments post-id query nil))
  ([post-id query cookie]
   (send-request :get (str "/api/posts/" post-id "/comments") {:query query :cookie cookie})))

(defn delete [cookie id]
  (send-request :delete (str "/api/comments/" id) {:cookie cookie}))

(defn vote-on-comment [cookie id direction]
  (send-request :put (str "/api/comments/" id "/vote")
                {:cookie cookie :json {:direction direction}}))

(defn shown
  "The chosen fields of each comment in the answer."
  [response & fields]
  (map (apply juxt fields) (get-in response [:body :comments])))

;; Straight to the database

(defn rows [table]
  (db/query (test-db/connection) {:select [:*] :from [table] :order-by [1 2]}))

(defn add-comments!
  "Each comment is a map with any of :parent-id, :upvotes and :downvotes. Ids start
  from 1 in every test."
  [post-id author-id comments]
  (db/query (test-db/connection)
            {:insert-into :comments
             :values (for [comment comments]
                       (merge {:post-id post-id :author-id author-id :body "Text"
                               :parent-id nil :upvotes 0 :downvotes 0}
                              comment))}))

(defn comment-count [post-id]
  (:comment-count (content/get-post (test-db/connection) post-id)))

(defn totals [id]
  (select-keys (get (comments/by-id (test-db/connection) [id]) id) [:upvotes :downvotes]))

(defn vote! [user-id comment-id direction]
  (voting/vote-on-comment! (test-db/connection)
                           {:user-id user-id :comment-id comment-id :direction direction}))

(defn write! [user-id post-id parent-id]
  (comments/create! (test-db/connection)
                    {:post-id post-id :author-id user-id :parent-id parent-id :body "Hi"}))

(defn fail [& _]
  (throw (ex-info "Simulated failure" {})))

(deftest writing-and-reading
  (let [ana (cookie (sign-up "ana"))
        ben (cookie (sign-up "ben"))]
    (create-post ana "Hello")
    (let [first-comment (write ana 1 "First")]
      (is (= 201 (:status first-comment)))
      (is (= {:id 1 :parent-id nil :author "ana" :body "First" :deleted false
              :score 0 :my-vote "none" :hidden-replies 0}
             (dissoc (:body first-comment) :created-at))))
    (write ana 1 "Second")
    (is (= 1 (:parent-id (:body (write ben 1 "Reply to first" 1)))))
    (let [answer (get-comments 1)]
      (is (= 200 (:status answer)))
      (is (= 0 (get-in answer [:body :hidden])))
      (is (= [[1 nil "ana" "First"] [3 1 "ben" "Reply to first"] [2 nil "ana" "Second"]]
             (shown answer :id :parent-id :author :body))))
    (testing "only below one comment"
      (is (= [[3]] (shown (get-comments 1 "parent=1") :id))))))

(deftest refused-comments
  (let [ana (cookie (sign-up "ana"))
        long-text #(str/join (repeat % "a"))]
    (create-post ana "Hello")
    (create-post ana "Another post")
    (write ana 1 "To delete")
    (write ana 1 "On the first post")
    (delete ana 1)
    (are [text parent-id] (= [422 "invalid"] (code (write ana 1 text parent-id)))
      "" nil
      " \n\t " nil
      (long-text 10001) nil
      "null \u0000 character" nil
      "Parent is deleted" 1
      "Parent is unknown" 999
      "Parent is not a number" "abc")
    (is (= [422 "invalid"] (code (write ana 2 "Parent is on another post" 2))))
    (is (= [422 "invalid"]
           (code (send-request :post "/api/posts/1/comments" {:cookie ana :json {}}))))
    (is (= 2 (count (rows :comments))))
    (is (= [2 0] (map comment-count [1 2])))
    (testing "the shortest and the longest text"
      (is (= [201 201] (map #(:status (write ana 1 (long-text %))) [1 10000]))))))

(deftest replying-while-the-parent-is-deleted
  (let [post (add-post!)
        [user] (add-users! 1)]
    (write! user post nil)
    (let [reply (jdbc/with-transaction+options [tx (test-db/connection)]
                  (comments/delete! tx 1 user)
                  (let [reply (future (write! user post 1))]
                    (is (= :waiting (deref reply 300 :waiting)))
                    reply))]
      (is (nil? @reply))
      (is (= 1 (count (rows :comments)))))))

(deftest unknown-posts-and-parents
  (let [ana (cookie (sign-up "ana"))]
    (create-post ana "Hello")
    (create-post ana "Another post")
    (write ana 1 "On the first post")
    (are [response] (= [404 "not-found"] (code response))
      (get-comments 999)
      (get-comments "abc")
      (write ana 999 "Hi")
      (get-comments 1 "parent=999")
      (get-comments 2 "parent=1"))
    (are [query] (= [422 "invalid"] (code (get-comments 1 query)))
      "sort=hot"
      "skip=-1"
      "skip=abc"
      "parent=abc")
    (testing "a deleted parent still has replies"
      (write ana 1 "Reply" 1)
      (delete ana 1)
      (is (= [[2]] (shown (get-comments 1 "parent=1") :id))))))

(deftest logged-out
  (let [ana (cookie (sign-up "ana"))]
    (create-post ana "Hello")
    (write ana 1 "Hi")
    (are [response] (= [401 "not-logged-in"] (code response))
      (write nil 1 "Hi")
      (delete nil 1)
      (vote-on-comment nil 1 "up"))
    (is (= [[1 "Hi" 0]] (shown (get-comments 1) :id :body :score)))))

(deftest deleting-someone-elses-comment
  (let [ana (cookie (sign-up "ana"))
        ben (cookie (sign-up "ben"))]
    (create-post ana "Hello")
    (write ana 1 "Mine")
    (is (= [403 "not-allowed"] (code (delete ben 1))))
    (is (= [["Mine" "ana" false]] (shown (get-comments 1) :body :author :deleted)))
    (delete ana 1)
    (let [before (rows :comments)]
      (is (= [403 "not-allowed"] (code (delete ben 1))))
      (is (= before (rows :comments))))))

(deftest deleting-your-own-comment
  (let [ana (cookie (sign-up "ana"))
        ben (cookie (sign-up "ben"))]
    (create-post ana "Hello")
    (write ana 1 "A secret")
    (write ben 1 "A reply" 1)
    (is (= 204 (:status (delete ana 1))))
    (is (= 204 (:status (delete ana 1))) "deleting it again is fine")
    (is (= [404 "not-found"] (code (delete ana 999))))
    (is (not (str/includes? (pr-str (rows :comments)) "A secret")))
    (is (= [[1 true nil nil] [2 false "ben" "A reply"]]
           (shown (get-comments 1) :id :deleted :author :body)))
    (is (= 2 (comment-count 1)) "it still shows, so it still counts")))

(deftest voting-on-missing-comments
  (let [ana (cookie (sign-up "ana"))]
    (create-post ana "Hello")
    (write ana 1 "Hi")
    (delete ana 1)
    (are [expected response] (= expected (code response))
      [404 "not-found"] (vote-on-comment ana 1 "up")
      [404 "not-found"] (vote-on-comment ana 999 "up")
      [404 "not-found"] (vote-on-comment ana "abc" "up")
      [422 "invalid"] (vote-on-comment ana 1 "sideways"))
    (is (empty? (rows :comment-votes)))
    (is (= {:upvotes 0 :downvotes 0} (totals 1)))))

(deftest comment-orders
  (let [post (add-post!)
        [user] (add-users! 1)]
    (add-comments! post user (for [[upvotes downvotes] [[0 17] [60 40] [0 0] [1 0] [1 0]
                                                        [0 0] [5 0]]]
                               {:upvotes upvotes :downvotes downvotes}))
    (are [query expected] (= expected (map first (shown (get-comments post query) :id)))
      nil [7 2 4 5 3 6 1]
      "sort=best" [7 2 4 5 3 6 1]
      "sort=top" [2 7 4 5 3 6 1]
      "sort=new" [7 6 5 4 3 2 1]
      "sort=new&skip=5" [2 1])))

(def long-thread
  "60 chains, each 25 levels deep, and 250 more top-level comments. Nobody voted, so
  all of them tie."
  (concat (for [n (range 1500)]
            {:parent-id (when (pos? (mod n 25)) n)})
          (repeat 250 {})))

(deftest reaching-every-comment
  (let [post (add-post!)
        [user] (add-users! 1)]
    (add-comments! post user long-thread)
    (doseq [order ["best" "top" "new"]]
      (let [ask (fn [parent skip]
                  (:body (get-comments post (cond-> (str "sort=" order "&skip=" skip)
                                              parent (str "&parent=" parent)))))]
        (is (= 200 (count (:comments (ask nil 0)))))
        (is (= (range 1 1751) (sort (follow-everything ask))) order)))))

(deftest changing-a-comment-vote
  (let [ana (cookie (sign-up "ana"))]
    (create-post ana "Hello")
    (write ana 1 "Hi")
    (are [direction score upvotes downvotes]
         (= [200 {:score score :my-vote direction} {:upvotes upvotes :downvotes downvotes}]
            (conj ((juxt :status :body) (vote-on-comment ana 1 direction)) (totals 1)))
      "up" 1 1 0
      "up" 1 1 0
      "down" -1 0 1
      "none" 0 0 0
      "down" -1 0 1
      "up" 1 1 0)
    (testing "only you see your vote"
      (is (= [["up" 1]] (shown (get-comments 1 nil ana) :my-vote :score)))
      (is (= [["none" 1]] (shown (get-comments 1) :my-vote :score))))
    (testing "the post with the same id has votes of its own"
      (is (= [0 "none"] ((juxt :score :my-vote)
                         (:body (send-request :get "/api/posts/1" {:cookie ana})))))
      (vote ana 1 "down")
      (is (= [["up" 1]] (shown (get-comments 1 nil ana) :my-vote :score))))))

(deftest comment-votes-at-once
  (let [post (add-post!)
        users (add-users! 20)]
    (dotimes [_ 3] (write! (first users) post nil))
    (at-once (repeat 20 #(vote! (first users) 1 "up")))
    (is (= {:upvotes 1 :downvotes 0} (totals 1)))
    (at-once (for [user users] #(vote! user 2 "up")))
    (is (= {:upvotes 20 :downvotes 0} (totals 2)))
    (at-once (for [user users, n (range 10)]
               #(vote! user 3 (nth ["up" "down" "none"] (mod (+ user (* 7 n)) 3)))))
    (let [stored (->> (rows :comment-votes)
                      (filter #(= 3 (:comment-id %)))
                      (map :direction)
                      frequencies)]
      (is (= {:upvotes (get stored 1 0) :downvotes (get stored -1 0)} (totals 3))))))

(deftest comment-vote-and-totals-are-saved-together
  (let [ana (cookie (sign-up "ana"))]
    (create-post ana "Hello")
    (write ana 1 "Hi")
    (with-redefs [comments/change-votes! fail]
      (is (= 500 (:status (vote-on-comment ana 1 "up")))))
    (is (empty? (rows :comment-votes)))))

(deftest counting-comments
  (let [ana (cookie (sign-up "ana"))]
    (create-post ana "Hello")
    (at-once (repeat 20 #(write! 1 1 nil)))
    (is (= 20 (:comment-count (:body (send-request :get "/api/posts/1")))))
    (is (= [20] (map :comment-count (:posts (:body (get-feed nil))))))
    (testing "a comment that isn't saved doesn't count"
      (is (= 422 (:status (write ana 1 "null \u0000 character"))))
      (is (= 20 (comment-count 1))))
    (testing "if the count fails, the comment isn't saved"
      (with-redefs [content/change-comment-count! fail]
        (is (= 500 (:status (write ana 1 "Hi")))))
      (is (= 20 (count (rows :comments)))))))

(defn- count-loaded-texts
  "How many rows with a comment's text come from the database while calling `f`."
  [f]
  (let [loaded (atom 0)
        query db/query]
    (with-redefs [db/query (fn [db statement]
                             (let [found (query db statement)]
                               (swap! loaded + (count (filter :body found)))
                               found))]
      (f))
    @loaded))

(deftest longer-threads-need-no-more-queries
  (let [ana (cookie (sign-up "ana"))
        post (add-post!)
        users (add-users! 30)
        load-page #(get-comments post nil ana)]
    (write! (first users) post nil)
    (let [for-one-comment (test-db/count-queries load-page)]
      (is (< 5 for-one-comment))
      ;; By many authors, and too many for one answer
      (doseq [user users]
        (add-comments! post user (repeat 20 {:parent-id 1})))
      (is (= for-one-comment (test-db/count-queries load-page))))
    (is (= 200 (count-loaded-texts load-page)))
    (is (= 3 (count-loaded-texts #(get-comments post "parent=1&skip=597"))))))

(deftest comments-without-names-or-votes
  (let [ana (cookie (sign-up "ana"))
        load-page #(shown (get-comments 1 nil ana) :body :deleted :author :score :my-vote)]
    (create-post ana "Hello")
    (write ana 1 "Hi")
    (vote-on-comment ana 1 "up")
    (is (= [["Hi" false "ana" 1 "up"]] (load-page)))
    (with-redefs [identity/usernames fail]
      (is (= [["Hi" false nil 1 "up"]] (load-page))))
    (with-redefs [voting/comment-votes-by fail]
      (is (= [["Hi" false "ana" 1 "none"]] (load-page))))))

(defn- wrong-totals
  "Everything whose stored total doesn't match the rows it counts."
  []
  (let [comments (rows :comments)
        comment-votes (group-by :comment-id (rows :comment-votes))
        post-votes (group-by :post-id (rows :votes))
        count-votes (fn [direction votes]
                      (count (filter #(= direction (:direction %)) votes)))]
    (concat
     (for [{:keys [id upvotes downvotes]} comments
           :let [votes (comment-votes id)]
           :when (not= [upvotes downvotes] [(count-votes 1 votes) (count-votes -1 votes)])]
       [:comment id])
     (for [{:keys [id score comment-count]} (rows :posts)
           :let [votes (post-votes id)]
           :when (not= [score comment-count]
                       [(- (count-votes 1 votes) (count-votes -1 votes))
                        (count (filter #(= id (:post-id %)) comments))])]
       [:post id]))))

(deftest recounting-comments
  (let [[post empty-post] (repeatedly 2 add-post!)
        [ana ben] (add-users! 2)
        spoil! (fn [table values ids]
                 (db/query (test-db/connection)
                           {:update table :set values :where [:in :id ids]}))]
    (dotimes [_ 3] (write! ana post nil))
    (vote! ana 1 "up")
    (vote! ben 1 "down")
    (vote! ben 2 "up")
    (comments/delete! (test-db/connection) 3 ana)
    (spoil! :comments {:upvotes 9 :downvotes 9} [1 3])
    (spoil! :posts {:comment-count 7 :score 5} [post empty-post])
    (is (= {:post-scores 2 :comment-scores 2 :comment-counts 2}
           (main/recount! (test-db/connection))))
    (is (empty? (wrong-totals)))
    (is (= [{:upvotes 1 :downvotes 1} {:upvotes 1 :downvotes 0} {:upvotes 0 :downvotes 0}]
           (map totals [1 2 3])))
    (is (= [3 0] (map comment-count [post empty-post])))
    (is (= {:post-scores 0 :comment-scores 0 :comment-counts 0}
           (main/recount! (test-db/connection))))))

(defn- slowly
  "Waits before calling `f`, so others have time to get in between."
  [f]
  (fn [& args]
    (Thread/sleep 100)
    (apply f args)))

(defn- be-busy
  "Votes and comments until `finished?` holds true. Returns how many comments it wrote."
  [user post finished?]
  (loop [n 0]
    (if @finished?
      n
      (let [comment-id (inc (mod n 3))
            ;; A different vote each time they come back to the same comment
            direction (nth ["up" "down" "none"] (mod (+ user (quot n 3)) 3))]
        (vote! user comment-id direction)
        (voting/vote! (test-db/connection)
                      {:user-id user :post-id post :direction direction})
        (write! user post comment-id)
        (recur (inc n))))))

(defn- spoil-every-total!
  "Gives a recount something to correct, so that it also has to change rows."
  []
  (db/query (test-db/connection)
            {:update :comments :set {:upvotes [:+ :upvotes 5]}})
  (db/query (test-db/connection)
            {:update :posts :set {:score [:+ :score 5]
                                  :comment-count [:+ :comment-count 5]}}))

(defn- recount-while-busy!
  "Nobody stops before the recount ends. Returns how many comments were written."
  [post users]
  (let [finished? (atom false)
        recount (fn []
                  (try
                    (main/recount! (test-db/connection))
                    (finally (reset! finished? true))))
        busy-people (for [user users] #(be-busy user post finished?))]
    (reduce + (rest (at-once (cons recount busy-people))))))

(deftest recounting-while-people-vote-and-comment
  (let [post (add-post!)
        users (add-users! 6)]
    (dotimes [_ 3] (write! (first users) post nil))
    (with-redefs [content/correct-scores! (slowly content/correct-scores!)
                  comments/correct-votes! (slowly comments/correct-votes!)
                  content/correct-comment-counts! (slowly content/correct-comment-counts!)]
      ;; Checked after every round, because the next recount would repair any damage
      (dotimes [_ 5]
        (spoil-every-total!)
        (let [before (count (rows :comments))
              written (recount-while-busy! post users)]
          (is (pos? written))
          (is (= (+ before written) (count (rows :comments))))
          (is (empty? (wrong-totals))))))))
