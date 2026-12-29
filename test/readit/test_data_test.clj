(ns readit.test-data-test
  "See docs/checklists/test-data.md for what these protect."
  (:require [clojure.string :as str]
            [clojure.test :refer [are deftest is testing use-fixtures]]
            [malli.core :as malli]
            [next.jdbc :as jdbc]
            [readit.api.schemas :as schemas]
            [readit.content :as content]
            [readit.db :as db]
            [readit.main :as main]
            [readit.search :as search]
            [readit.search.matches :as matches]
            [readit.test-data :as test-data]
            [readit.test-data.chance :as chance]
            [readit.test-data.people :as people]
            [readit.test-data.votes :as votes]
            [readit.test-db :as test-db :refer [at-once]]
            [readit.test-http :refer [code cookie create-post password send-request sign-up
                                      vote]]))

(use-fixtures :each test-db/empty-tables)

;; Helpers

(defn add! []
  (test-data/add! (test-db/connection) 1))

(def tables [:users :sessions :posts :votes :comments :comment-votes :outbox])

(defn rows [table]
  (db/query (test-db/connection) {:select [:*] :from [table]}))

(defn everything
  "Every row of every table. Session tokens are byte arrays, which are only equal to
  themselves, so they become plain lists."
  []
  (into {} (for [table tables]
             [table (set (map #(cond-> % (:token-hash %) (update :token-hash seq))
                              (rows table)))])))

(defn amounts []
  (update-vals (everything) count))

(defn comment-on [cookie post-id text]
  (get-in (send-request :post (str "/api/posts/" post-id "/comments")
                        {:cookie cookie :json {:body text}})
          [:body :id]))

(defn vote-on-comment [cookie id direction]
  (send-request :put (str "/api/comments/" id "/vote")
                {:cookie cookie :json {:direction direction}}))

(defn add-real-people!
  "Ana has a post, with a vote and a comment by Ben, whose comment has a vote."
  []
  (let [ana (cookie (sign-up "ana"))
        ben (cookie (sign-up "ben"))
        post-id (get-in (create-post ana "A real post") [:body :id])
        comment-id (comment-on ben post-id "A real comment")]
    (vote ben post-id "up")
    (vote-on-comment ana comment-id "down")))

(defn feed-ids [sort]
  (loop [cursor nil, seen []]
    (let [query (str "sort=" sort (when cursor (str "&cursor=" cursor)))
          {:keys [posts next-cursor]} (:body (send-request :get "/api/feed" {:query query}))
          seen (into seen (map :id) posts)]
      (if next-cursor (recur next-cursor seen) seen))))

;; The database that holds real accounts

(deftest existing-data-is-untouched
  (add-real-people!)
  (let [before (everything)]
    (is (= {:users 2 :sessions 2 :posts 1 :votes 1 :comments 1 :comment-votes 1 :outbox 1}
           (update-vals before count)))
    (add!)
    (let [after (everything)]
      (doseq [table tables]
        (is (every? (after table) (before table)) (str table)))
      (testing "and nobody made-up voted or commented on it"
        (is (= 1 (count (filter #(= 1 (:post-id %)) (:votes after)))))
        (is (= 1 (count (filter #(= 1 (:post-id %)) (:comments after)))))
        (is (= 1 (count (filter #(= 1 (:comment-id %)) (:comment-votes after)))))))))

(deftest running-it-twice
  (add!)
  (let [before (everything)]
    (is (= "The test data is already there. Nothing was added."
           (main/describe-added (add!))))
    (testing "also when asking for more"
      (is (nil? (test-data/add! (test-db/connection) 2))))
    (is (= before (everything)))))

(deftest two-runs-at-once
  (let [results (at-once [add! add!])]
    (is (= 1 (count (remove nil? results))))
    (is (= 500 (count (rows :users))))
    (is (= 300 (count (rows :posts))))))

(deftest failing-halfway
  (add-real-people!)
  (let [before (everything)
        add-post! content/add-made-up-post!
        posts (atom 0)]
    (with-redefs [content/add-made-up-post!
                  (fn [tx post]
                    (when (= 150 (swap! posts inc))
                      (throw (ex-info "The power went out" {})))
                    (add-post! tx post))]
      (is (thrown-with-msg? Exception #"The power went out" (add!))))
    (is (= 150 @posts))
    (is (= before (everything)))
    (testing "it can be run again"
      (is (= 300 (:posts (add!))))
      (is (= 301 (count (rows :posts)))))))

(deftest names-that-are-taken
  (let [writer (:username (first (people/people 1 (java.time.Instant/now))))
        ;; The same name in capitals is the same name
        real-name (str/upper-case writer)
        session (cookie (sign-up real-name))
        {:keys [id]} (:body (create-post session "My own post"))
        account #(first (filter (comp #{real-name} :username) (rows :users)))
        before (account)]
    (is (= 499 (:people (add!))))
    (is (= before (account)))
    (testing "the password still works"
      (is (= 200 (:status (send-request :post "/api/session"
                                        {:json {:username real-name :password password}})))))
    (testing "nothing made-up is theirs"
      (let [theirs #(filter (comp #{(:id before)} %1) (rows %2))]
        (is (= [id] (map :id (theirs :author-id :posts))))
        (is (empty? (theirs :author-id :comments)))
        (is (empty? (theirs :user-id :votes)))
        (is (empty? (theirs :user-id :comment-votes)))))))

(deftest nobody-can-log-in-as-them
  (add!)
  (doseq [username (map :username (take 3 (rows :users)))
          attempt ["" "none" password (apply str (repeat 64 "0"))]]
    (is (= [401 "wrong-credentials"]
           (code (send-request :post "/api/session"
                               {:json {:username username :password attempt}}))))))

(deftest stored-totals-are-right
  (add-real-people!)
  (add!)
  (is (= {:post-scores 0 :comment-scores 0 :comment-counts 0}
         (main/recount! (test-db/connection)))))

(deftest one-vote-each
  (testing "in the plain data"
    (doseq [amount [0 1 100 450 10000]]
      (let [voters (map :user-id (votes/votes (range 500) amount 0.5 [:test amount]))]
        (is (= (min amount 450) (count voters)))
        (is (= voters (distinct voters))))))
  (testing "in the database"
    (add!)
    (are [table target] (= [[1]] (distinct (map (comp vector val)
                                                (frequencies (map (juxt target :user-id)
                                                                  (rows table))))))
      :votes :post-id
      :comment-votes :comment-id)))

(deftest times-make-sense
  (add!)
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

(defn what-was-added
  "Everything except times, which depend on when the command ran."
  []
  (update-vals (dissoc (everything) :outbox)
               (fn [rows] (set (map #(dissoc % :created-at :hot-rank) rows)))))

(deftest the-same-every-time
  (add!)
  (let [first-time (what-was-added)]
    (test-db/empty-tables add!)
    (is (= first-time (what-was-added))))
  (testing "on every computer: these numbers never change"
    (is (= [0.7284493322949857 0.7056759702973068]
           (map chance/number [[:title 1] [:title 2]])))))

;; What is there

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

(deftest the-usual-amounts
  (let [start (System/currentTimeMillis)
        added (add!)
        took (- (System/currentTimeMillis) start)
        scores (map :score (rows :posts))
        in-range (fn [low high] (count (filter #(<= low % high) scores)))]
    (is (< took 30000) "milliseconds")
    (testing "the command reports what is in the database"
      (is (= added (dissoc (update-keys (amounts) #(if (= :users %) :people %))
                           :sessions :outbox))))
    (is (= {:people 500 :posts 300} (select-keys added [:people :posts])))
    (is (<= 2800 (:comments added) 3200))
    (is (= 50 (count (set (map :author-id (concat (rows :posts) (rows :comments)))))))
    (testing "uneven votes"
      (is (<= 150 (in-range 1 20)))
      (is (<= 20 (in-range 100 500)))
      (is (<= 5 (in-range -500 -1) 25)))))

(deftest a-long-thread
  (add!)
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
  (add!)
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

(deftest every-community-has-posts
  (jdbc/execute-one! (test-db/connection) ["insert into communities (name) values ('Kites')"])
  (try
    (add!)
    (let [by-community (frequencies (map :community-id (rows :posts)))]
      (is (= (set (map :id (rows :communities))) (set (keys by-community))))
      (is (every? #(<= 5 %) (vals by-community))))
    (testing "Hot and New give different orders"
      (let [hot (feed-ids "hot")
            new (feed-ids "new")]
        (is (= 300 (count hot)))
        (is (= (set hot) (set new)))
        (is (not= hot new))
        (testing "and a page doesn't repeat a title"
          (let [title (into {} (map (juxt :id :title)) (rows :posts))]
            (doseq [page (concat (partition 25 hot) (partition 25 new))]
              (is (apply distinct? (map title page))))))))
    (finally
      (db/query (test-db/connection) {:delete-from :posts})
      (db/query (test-db/connection) {:delete-from :communities :where [:= :name "Kites"]}))))

(defn wait-until-empty! [table]
  (let [give-up-at (+ (System/currentTimeMillis) 60000)]
    (while (and (seq (rows table)) (< (System/currentTimeMillis) give-up-at))
      (Thread/sleep 100))))

(defn words-to-search
  "As much of a title as fits in a search."
  [title]
  (if (<= (count title) 200)
    title
    (subs title 0 (str/last-index-of title " " 200))))

(deftest search-finds-every-post
  (search/rebuild! (test-db/connection) test-db/elastic) ; an empty index
  (add!)
  (is (= 300 (count (rows :outbox))))
  (let [worker (search/start-worker! (test-db/connection) test-db/elastic {})]
    (try (wait-until-empty! :outbox)
         (finally (search/stop-worker! worker))))
  (is (empty? (rows :outbox)))
  (Thread/sleep 1500) ; new posts can be found after at most a second
  (is (empty? (remove (fn [{:keys [id title]}]
                        (contains? (matches/text-scores test-db/elastic (words-to-search title))
                                   id))
                      (rows :posts)))))

(deftest ten-times-as-much
  (let [added (test-data/add! (test-db/connection) 10)]
    (is (= {:people 5000 :posts 3000} (select-keys added [:people :posts])))
    (is (<= 21000 (:comments added) 30000))
    (is (= {:post-scores 0 :comment-scores 0 :comment-counts 0}
           (main/recount! (test-db/connection))))))

(deftest the-number-after-the-command
  (are [times text] (= times (main/times text))
    1 nil
    1 "1"
    10 "10"
    nil "0"
    nil "-1"
    nil "ten"
    nil "1000000"
    nil ""))
