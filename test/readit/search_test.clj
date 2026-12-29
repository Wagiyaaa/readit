(ns readit.search-test
  "See docs/checklists/search.md for what these protect."
  (:require [clojure.string :as str]
            [clojure.test :refer [are deftest is testing use-fixtures]]
            [integrant.core :as ig]
            [next.jdbc :as jdbc]
            [readit.content :as content]
            [readit.db :as db]
            [readit.e2e-server :as e2e-server]
            [readit.main :as main]
            [readit.outbox :as outbox]
            [readit.search :as search]
            [readit.search.elastic :as elastic]
            [readit.search.index :as index]
            [readit.search.matches :as matches]
            [readit.search.worker :as worker]
            [readit.test-db :as test-db]
            [readit.test-elastic :as test-elastic]
            [readit.test-http :refer [code cookie create-post send-request sign-up vote]]
            [ring.util.codec :as codec]))

(use-fixtures :each test-db/empty-tables)

;; Helpers

(def short-waits
  "So that tests don't take minutes."
  {:idle 50 :locked 100 :fault 300
   :first-retry 200 :last-retry 1600
   :first-rebuild 200 :last-rebuild 800})

(def usual-waits {})

(defn add-user! []
  (:id (db/query-one (test-db/connection)
                     {:insert-into :users
                      :values [{:username (str (random-uuid)) :password-hash "none"}]
                      :returning [:id]})))

(defn add-post!
  "Saves a post as the app does. Returns its id."
  ([title] (add-post! title ""))
  ([title body]
   (:id (content/create-post! (test-db/connection)
                              {:community-id 1 :author-id (add-user!)
                               :title title :body body}))))

(defn rows []
  (db/query (test-db/connection) {:select [:*] :from [:outbox] :order-by [:id]}))

(defn empty-outbox! []
  (db/query (test-db/connection) {:delete-from :outbox}))

(defn find-page
  ([q] (find-page q 1))
  ([q page]
   (send-request :get "/api/search"
                 {:query (str "q=" (codec/form-encode q) "&page=" page)})))

(defn found [q]
  (map :title (:posts (:body (find-page q)))))

(defn wait-until
  "Whether `check` becomes true within `ms`."
  [ms check]
  (let [end (+ (System/currentTimeMillis) ms)]
    (loop []
      (cond
        (check) true
        (< end (System/currentTimeMillis)) false
        :else (do (Thread/sleep 25) (recur))))))

(defn rebuild! []
  (search/rebuild! (test-db/connection) test-db/elastic))

(defn elastic-at
  "The test search, but reached at `url`."
  [url]
  (assoc test-db/elastic :url url))

(defn with-worker [elastic waits f]
  (let [worker (search/start-worker! (test-db/connection) elastic waits)]
    (try (f) (finally (search/stop-worker! worker)))))

(defn with-server
  "Calls `f` with a server that answers as `respond` says. See test-elastic."
  [respond f]
  (let [server (test-elastic/start! respond)]
    (try (f server) (finally ((:stop server))))))

(defn indexes []
  (index/list-indexes test-db/elastic))

(defn asked-for?
  "Has the server been asked for a path that contains `part`?"
  [server part]
  (some #(str/includes? (:path %) part) @(:requests server)))

(defn holding
  "Answers normally, but waits for the promise `released` before answering a path
  that contains `part`."
  [part released]
  (fn [request]
    (when (str/includes? (:path request) part)
      (deref released 20000 nil))
    (test-elastic/forward request)))

;; Finding

(deftest finding-a-new-post
  (rebuild!)
  (let [session (cookie (sign-up "ana"))]
    (with-worker test-db/elastic usual-waits
      (fn []
        (Thread/sleep 200) ; so the worker is already waiting for work
        (send-request :post "/api/posts"
                      {:cookie session :json {:community "baking" :title "My sourdough"
                                              :body "Needs rye"}})
        (is (wait-until 5000 #(= ["My sourdough"] (found "sourdough") (found "rye"))))
        (is (empty? (rows)))
        (testing "looks as it does in the feed"
          (is (= (:posts (:body (send-request :get "/api/feed")))
                 (:posts (:body (find-page "sourdough"))))))))))

(deftest misspelled-words
  (add-post! "Sourdough for beginners")
  (add-post! "Something else")
  (rebuild!)
  (is (= ["Sourdough for beginners"] (found "sourdoh"))))

(deftest every-word-must-match
  (add-post! "Sourdough" "starter")
  (add-post! "Sourdough" "flour")
  (add-post! "The one" "starter")
  (rebuild!)
  (is (= 1 (count (found "sourdough starter"))))
  (is (= 1 (count (found "sourdough-starter"))))
  (testing "small words count too"
    (is (= ["The one"] (found "the starter")))
    (is (= [] (found "the sourdough")))))

(deftest titles-count-three-times
  (let [in-text (add-post! "Baking bread" "sourdough notes")
        in-title (add-post! "Sourdough notes" "baking bread")]
    (rebuild!)
    (let [scores (matches/text-scores test-db/elastic "sourdough")
          ratio (/ (scores in-title) (scores in-text))]
      (is (< 2.99 ratio 3.01)))
    (is (= ["Sourdough notes" "Baking bread"] (found "sourdough")))))

(deftest score-adjustment
  (are [points expected] (< (abs (- expected (matches/adjusted-score 10.0 points))) 1e-9)
    1000 16.0
    10 12.0
    1 10.0
    0 10.0
    -1 10.0
    -10 8.0
    -1000 4.0))

(deftest order-by-text-and-votes
  (let [set-post (fn [body score day]
                   (db/query (test-db/connection)
                             {:update :posts
                              :set {:score score
                                    :created-at [:cast (str "2026-01-0" day) :timestamptz]}
                              :where [:= :id (add-post! "Bread" body)]}))]
    (set-post "worst" -1000 9)
    (set-post "newer" 0 5) ; an equal score, but a lower id than "older"
    (set-post "older" 0 4)
    (set-post "best" 1000 1)
    (set-post "bad" -10 9)
    (set-post "good" 10 1)
    (rebuild!)
    (is (= ["best" "good" "newer" "older" "bad" "worst"]
           (map :body (:posts (:body (find-page "bread"))))))
    (testing "a much better match beats votes"
      (add-post! "Something long about many other things" "bread")
      (db/query (test-db/connection)
                {:update :posts :set {:score 1000}
                 :where [:like :title "Something%"]})
      (rebuild!)
      (is (= "Bread" (second (found "bread")))))))

(deftest voting-changes-the-order
  (let [session (cookie (sign-up "ana"))
        older (:id (:body (create-post session "Bread older")))]
    (create-post session "Bread newer")
    ;; With 1 point each, one more vote is enough to change the order
    (db/query (test-db/connection) {:update :posts :set {:score 1}})
    (rebuild!)
    (empty-outbox!)
    (with-server test-elastic/forward
      (fn [server]
        (with-worker (elastic-at (:url server)) short-waits
          (fn []
            (is (= ["Bread newer" "Bread older"] (found "bread")))
            (is (= 200 (:status (vote session older "up"))))
            (is (= ["Bread older" "Bread newer"] (found "bread")))
            (is (empty? (rows)))
            (Thread/sleep 300) ; several rounds of the worker
            (is (= #{"GET"} (set (map :method @(:requests server)))))))))))

(deftest refused-searches
  (rebuild!)
  (are [query] (= [422 "invalid"]
                  (code (send-request :get "/api/search" {:query query})))
    nil
    "q="
    "q=%20%20"
    "page=1"
    (str "q=" (str/join (repeat 201 "a")))
    "q=bread&page=0"
    "q=bread&page=5"
    "q=bread&page=two")
  (are [query] (= 200 (:status (send-request :get "/api/search" {:query query})))
    "q=bread"
    (str "q=" (str/join (repeat 200 "a")))
    "q=bread&page=4"))

(deftest special-characters-are-text
  (add-post! "Bread & butter")
  (add-post! "Cake")
  (rebuild!)
  (doseq [character ["\"" "*" "(" ")" "\\" "/" "[" "{" "~" "^" "?" ":" "!" "+" "-" "&&"
                     "||" "<" ">" "=" "'" "." "_" "…" "%" "\u0000"]]
    (testing (pr-str character)
      (is (= ["Bread & butter"] (found (str "bread " character))))
      (is (= ["Bread & butter"] (found (str character "bread" character))))
      (is (= [200 []] ((juxt :status (comp :posts :body)) (find-page character))))))
  (testing "not as a search language"
    (is (= [] (found "bread OR cake")))
    (is (= [] (found "NOT cake")))
    (is (= [] (found "*ead")))
    (is (= [] (found "title:cake")))))

(deftest long-searches
  ;; 1,000 different words of 3 letters, so each has many similar ones
  (let [letters "abcdefghij"
        all-words (for [a letters, b letters, c letters] (str a b c))]
    (doseq [some-words (partition 100 all-words)]
      (add-post! "Words" (str/join " " some-words)))
    (rebuild!)
    (is (= 200 (:status (find-page (str/join " " (take-nth 20 all-words))))))))

(deftest result-pages
  (dotimes [n 101] (add-post! (str "Bread " n)))
  (rebuild!)
  (let [pages (map #(:body (find-page "bread" %)) [1 2 3 4])
        ids (map :id (mapcat :posts pages))]
    (is (= [25 25 25 25] (map (comp count :posts) pages)))
    (is (= [2 3 4 nil] (map :next-page pages)))
    (is (= 100 (count (set ids))))
    (testing "deleted posts leave no holes"
      (db/query (test-db/connection) {:delete-from :posts :where [:in :id (take 60 ids)]})
      (let [pages (map #(:body (find-page "bread" %)) [1 2 3])]
        (is (= [25 15 0] (map (comp count :posts) pages)))
        (is (= [2 nil nil] (map :next-page pages)))))))

(deftest queries-for-many-results
  (let [session (cookie (sign-up "ana"))
        queries #(test-db/count-queries
                  (fn [] (send-request :get "/api/search" {:cookie session :query "q=bread"})))]
    (add-post! "Bread")
    (rebuild!)
    (let [for-one-post (queries)]
      (dotimes [_ 20] (add-post! "Bread"))
      (rebuild!)
      (is (= 21 (count (found "bread"))))
      (is (< 3 for-one-post))
      (is (= for-one-post (queries))))))

;; Saving posts, and the worker

(deftest post-and-outbox-row-are-saved-together
  (let [session (cookie (sign-up "ana"))
        add! outbox/add!]
    (testing "both"
      (create-post session "Hello")
      (is (= [["post-saved" 1]] (map (juxt :topic :subject-id) (rows)))))
    (empty-outbox!)
    (testing "neither"
      (with-redefs [outbox/add! (fn [& args]
                                  (apply add! args)
                                  (throw (ex-info "Simulated failure" {})))]
        (is (= 500 (:status (create-post session "Not saved")))))
      (is (empty? (rows)))
      (is (= 1 (count (:posts (:body (send-request :get "/api/feed")))))))))

(deftest two-workers
  (rebuild!)
  (let [ids (doall (for [n (range 60)] (add-post! (str "Bread " n))))]
    (with-server (fn [request]
                   (Thread/sleep 5)
                   (test-elastic/forward request))
      (fn [server]
        (let [elastic (elastic-at (:url server))]
          (with-worker elastic short-waits
            (fn []
              (with-worker elastic short-waits
                #(is (wait-until 10000 (comp empty? rows))))))
          (let [writes (fn [id] (count (filter #(test-elastic/write-to? % id)
                                               @(:requests server))))]
            (is (= #{1} (set (map writes ids))))))))))

(deftest workers-skip-rows-that-are-taken
  (run! add-post! ["One" "Two" "Three"])
  (let [db (test-db/connection)
        take-two (fn [tx] (map :subject-id (outbox/take-due! tx "post-saved" 2)))]
    (jdbc/with-transaction+options [first-worker db]
      (is (= [1 2] (take-two first-worker)))
      (let [second-worker (future (jdbc/with-transaction+options [tx db] (take-two tx)))]
        (is (= [3] (deref second-worker 3000 :waited)))))))

(deftest a-crash-before-deleting-the-row
  (rebuild!)
  (add-post! "Bread")
  (with-server test-elastic/forward
    (fn [server]
      (with-redefs [outbox/finish! (fn [& _] (throw (ex-info "Simulated crash" {})))]
        (with-worker (elastic-at (:url server)) short-waits
          (fn [] (is (wait-until 5000 #(asked-for? server "/_doc/1?"))))))))
  (is (= 1 (count (rows))))
  (with-worker test-db/elastic short-waits
    #(is (wait-until 5000 (comp empty? rows))))
  (is (= ["Bread"] (do (index/refresh! test-db/elastic (:name (first (indexes))))
                       (found "bread"))))
  (is (= 1 (get-in (elastic/send-ok! test-db/elastic
                                     {:method "GET" :timeout-ms 5000
                                      :path (str "/" (:alias test-db/elastic) "/_count")})
                   [:body "count"]))))

(defn gaps-between-tries [server post-id]
  (->> @(:requests server)
       (filter #(test-elastic/write-to? % post-id))
       (map :at)
       (partition 2 1)
       (map (fn [[earlier later]] (- later earlier)))))

(deftest posts-that-are-always-refused
  (doseq [status [400 413]]
    (testing status
      (test-db/empty-tables #())
      (rebuild!)
      (let [refused (add-post! "Bread refused")]
        (add-post! "Bread fine")
        (with-server (test-elastic/refusing refused status)
          (fn [server]
            (with-worker (elastic-at (:url server)) (assoc short-waits :fault 60000)
              (fn []
                (is (wait-until 5000 #(= ["Bread fine"] (found "bread"))))
                (is (wait-until 5000 #(<= 3 (count (gaps-between-tries server refused)))))
                ;; 200, 400 and 800 ms, and up to 50 ms more because of :idle
                (let [[one two three] (gaps-between-tries server refused)]
                  (is (<= 200 one))
                  (is (<= 400 two))
                  (is (<= 800 three)))
                (is (= [refused] (map :subject-id (rows))))))))))))

(deftest waiting-longer-after-each-try
  (let [{:keys [first-retry last-retry first-rebuild last-rebuild]} worker/default-waits]
    (is (= [5000 10000 20000] (map #(worker/backoff first-retry last-retry %) [0 1 2])))
    (is (= 300000 (worker/backoff first-retry last-retry 6)))
    (is (= 300000 (worker/backoff first-retry last-retry 1000)))
    (is (= [5000 10000 20000 40000 60000]
           (map #(worker/backoff first-rebuild last-rebuild %) (range 5))))))

(deftest a-post-that-always-fails
  (rebuild!)
  (let [failing (add-post! "Bread failing")]
    (run! add-post! ["Bread 1" "Bread 2" "Bread 3"])
    (with-server (test-elastic/refusing failing 500)
      (fn [server]
        (with-worker (elastic-at (:url server)) short-waits
          (fn []
            (is (wait-until 5000 #(= 3 (count (found "bread")))))
            (testing "also for posts written later"
              (add-post! "Bread 4")
              (is (wait-until 5000 #(= 4 (count (found "bread"))))))
            (is (= [failing] (map :subject-id (rows))))))))))

;; Elasticsearch is down

(defn system-config [elastic-url]
  (-> (main/config)
      (assoc-in [::main/pool :url] (test-db/url (test-db/database-name "readit_test")))
      (assoc-in [::main/elastic :url] elastic-url)
      (assoc-in [::main/elastic :alias] (:alias test-db/elastic))
      (assoc-in [::main/server :port] 0)))

(defn milliseconds [f]
  (let [start (System/nanoTime)]
    (f)
    (/ (- (System/nanoTime) start) 1e6)))

(defn check-everything-but-search [app]
  (let [send (fn [method uri options] (send-request method uri (assoc options :app app)))
        session (cookie (send :post "/api/users" {:json {:username "ana"
                                                         :password "correct horse battery"}}))
        post (send :post "/api/posts" {:cookie session
                                       :json {:community "baking" :title "Hello"}})]
    (is (= 201 (:status post)))
    (is (= 200 (:status (send :put "/api/posts/1/vote" {:cookie session
                                                        :json {:direction "up"}}))))
    (is (= [["Hello" 1]]
           (map (juxt :title :score) (:posts (:body (send :get "/api/feed" {}))))))
    (is (< (milliseconds
            #(is (= [503 "search-unavailable"]
                    (code (send :get "/api/search" {:query "q=hello"})))))
           3000))))

(deftest everything-else-works-without-elasticsearch
  (let [check (fn [url]
                (let [system (ig/init (system-config url))]
                  (try
                    (check-everything-but-search (::main/app system))
                    (finally (ig/halt! system)))))]
    (testing "nothing listens"
      (check (str "http://127.0.0.1:" (test-elastic/unused-port))))
    (test-db/empty-tables #())
    (testing "it never answers"
      (with-server (constantly :never) #(check (:url %))))
    (test-db/empty-tables #())
    (testing "it stops halfway through an answer"
      (with-server (constantly {:status 200 :body {} :cut-short? true}) #(check (:url %)))))
  (testing "it works, but the alias is missing"
    (is (= [503 "search-unavailable"] (code (find-page "hello"))))))

(deftest when-elasticsearch-comes-back
  (rebuild!)
  (testing "after refusing connections"
    (let [port (test-elastic/unused-port)]
      (with-worker (elastic-at (str "http://127.0.0.1:" port)) usual-waits
        (fn []
          (add-post! "Bread")
          (Thread/sleep 1500)
          (let [server (test-elastic/start! test-elastic/forward port)]
            (try
              (is (wait-until 10000 #(= ["Bread"] (found "bread"))))
              (finally ((:stop server)))))))))
  (testing "after not answering"
    (let [working? (atom false)]
      (with-server #(if @working? (test-elastic/forward %) :never)
        (fn [server]
          (with-worker (elastic-at (:url server)) usual-waits
            (fn []
              (add-post! "Cake")
              (Thread/sleep 100)
              (reset! working? true)
              (is (wait-until 10000 #(= ["Cake"] (found "cake")))))))))))

;; Rebuilding

(deftest the-rebuild-command
  (add-post! "Bread")
  (empty-outbox!)
  (let [config (system-config test-db/elastic-url)]
    (with-redefs [main/config (constantly config)]
      (is (str/includes? (with-out-str (main/-main "rebuild-search")) "up to date"))))
  (is (= ["Bread"] (found "bread")))
  (is (= [true] (map :live? (indexes)))))

(deftest a-post-saved-during-a-rebuild
  (add-post! "Bread before")
  (rebuild!)
  (empty-outbox!)
  (let [released (promise)]
    (with-server (holding "/_aliases" released)
      (fn [server]
        (with-worker test-db/elastic short-waits
          (fn []
            (let [rebuild (future (search/rebuild! (test-db/connection)
                                                   (elastic-at (:url server))))]
              ;; By now it has read the posts, but not switched
              (is (wait-until 10000 #(asked-for? server "/_aliases")))
              (add-post! "Bread during")
              (Thread/sleep 1500) ; time for the worker to write it to the old index
              (is (= ["Bread before"] (found "bread")))
              (is (= 1 (count (rows))))
              (deliver released true)
              (deref rebuild 10000 nil)
              (is (wait-until 5000 #(= #{"Bread before" "Bread during"}
                                       (set (found "bread")))))
              (is (= 1 (count (indexes)))))))))))

(defn failing-at [part]
  (fn [request]
    (if (str/includes? (:path request) part)
      {:status 500 :body {}}
      (test-elastic/forward request))))

(deftest a-rebuild-that-crashed
  (add-post! "Bread")
  (rebuild!)
  (let [create-index (fn [index-name]
                       (elastic/send-ok! test-db/elastic {:method "PUT" :timeout-ms 10000
                                                          :path (str "/" index-name)}))
        someone-elses (str (:alias test-db/elastic) "-other-1798502400000")
        exists? (fn [index-name]
                  (elastic/success? (elastic/send! test-db/elastic
                                                   {:method "GET" :timeout-ms 5000
                                                    :path (str "/" index-name)})))]
    (create-index someone-elses)
    (try
      (with-server (failing-at "/_aliases")
        (fn [server]
          (is (thrown? Exception (search/rebuild! (test-db/connection)
                                                  (elastic-at (:url server)))))))
      (is (= {true 1, false 1} (frequencies (map :live? (indexes)))))
      (is (= ["Bread"] (found "bread")))
      (rebuild!)
      (is (= [true] (map :live? (indexes))))
      (is (= ["Bread"] (found "bread")))
      (is (exists? someone-elses))
      (finally (index/delete! test-db/elastic someone-elses)))))

(deftest rebuilds-that-fail-halfway
  (add-post! "Bread")
  (with-server (failing-at "/_bulk")
    (fn [server]
      (dotimes [_ 5]
        (is (thrown? Exception (search/rebuild! (test-db/connection)
                                                (elastic-at (:url server))))))))
  (is (= [false] (map :live? (indexes)))))

(deftest a-rebuild-waits-before-deleting
  (add-post! "Bread")
  (let [released (promise)]
    (with-server (holding "/_refresh" released)
      (fn [server]
        (let [first-rebuild (future (search/rebuild! (test-db/connection)
                                                     (elastic-at (:url server))))]
          (is (wait-until 10000 #(asked-for? server "/_refresh")))
          (let [unfinished (indexes)
                second-rebuild (future (rebuild!))]
            (Thread/sleep 1000)
            (is (= unfinished (indexes)))
            (deliver released true)
            (is (not= :failed (deref first-rebuild 10000 :failed)))
            (is (not= :failed (deref second-rebuild 10000 :failed)))
            (is (= [true] (map :live? (indexes))))))))))

(deftest a-rebuild-that-lost-its-lock
  (add-post! "Bread")
  (let [released (promise)]
    (with-server (holding "/_refresh" released)
      (fn [server]
        (let [rebuild (future (search/rebuild! (test-db/connection)
                                               (elastic-at (:url server))))]
          (is (wait-until 10000 #(asked-for? server "/_refresh")))
          (db/query (test-db/connection)
                    {:select [[[:pg_terminate_backend :pid]]]
                     :from [:pg-locks]
                     :where [:and
                             [:= :locktype "advisory"]
                             [:= :database {:select [:oid] :from [:pg-database]
                                            :where [:= :datname [:current_database]]}]]})
          (deliver released true)
          (is (thrown? Exception @rebuild))
          (is (= [false] (map :live? (indexes)))))))))

(deftest posts-from-before-search
  (add-post! "Bread")
  (empty-outbox!)
  (let [system (ig/init (system-config test-db/elastic-url))]
    (try
      (is (wait-until 10000 #(= ["Bread"] (found "bread"))))
      (finally (ig/halt! system)))))

(deftest building-the-index-despite-a-bad-post
  (doseq [status [400 500]]
    (testing status
      (test-db/empty-tables #())
      (let [bad (add-post! "Bread bad")]
        (run! add-post! ["Bread 1" "Bread 2"])
        (empty-outbox!)
        (with-server (test-elastic/refusing bad status)
          (fn [server]
            (with-worker (elastic-at (:url server)) short-waits
              (fn []
                (is (wait-until 10000 #(= #{"Bread 1" "Bread 2"} (set (found "bread")))))
                (is (= [bad] (map :subject-id (rows))))))))
        (testing "it is found once Elasticsearch accepts it"
          (with-worker test-db/elastic short-waits
            #(is (wait-until 5000 (fn [] (= 3 (count (found "bread"))))))))))))

(defn stored-settings []
  (let [{:keys [body]} (elastic/send-ok! test-db/elastic
                                         {:method "GET" :timeout-ms 5000
                                          :path (str "/" (:alias test-db/elastic))})
        [[_ {:strs [settings mappings]}]] (seq body)]
    [(get-in settings ["index" "number_of_replicas"])
     (get-in settings ["index" "analysis" "analyzer" "post_text" "type"])
     (get mappings "dynamic")
     (get-in mappings ["properties" "title" "analyzer"])]))

(deftest the-index-has-our-settings
  (let [port (test-elastic/unused-port)]
    ;; Elasticsearch is down when the worker starts
    (with-worker (elastic-at (str "http://127.0.0.1:" port)) short-waits
      (fn []
        (add-post! "Bread")
        (Thread/sleep 500)
        (let [server (test-elastic/start! test-elastic/forward port)]
          (try
            (is (wait-until 10000 #(= ["Bread"] (found "bread"))))
            (finally ((:stop server))))))))
  (is (= ["0" "english" "strict" "post_text"] (stored-settings))))

(deftest writing-never-creates-an-index
  (let [ask (fn [method]
              (:status (elastic/send! test-db/elastic
                                      {:method method :timeout-ms 5000
                                       :path (str "/" (:alias test-db/elastic))})))]
    (try
      (is (= 404 (index/save-post! test-db/elastic {:id 1 :title "Bread" :body ""})))
      (is (= 404 (ask "GET")))
      ;; An index with the alias's own name would break every later test
      (finally (ask "DELETE")))))

(deftest two-workers-starting-at-once
  (add-post! "Bread")
  (with-server (fn [request]
                 ;; Slow, so that both find no index
                 (Thread/sleep 100)
                 (test-elastic/forward request))
    (fn [server]
      (let [elastic (elastic-at (:url server))]
        (with-worker elastic short-waits
          (fn []
            (with-worker elastic short-waits
              (fn []
                (is (wait-until 10000 #(= ["Bread"] (found "bread"))))
                (is (wait-until 5000 (comp empty? rows)))
                (Thread/sleep 500)))))
        (is (= [true] (map :live? (indexes))))
        (testing "only one of them built it"
          (is (= 1 (count (filter #(= "PUT" (:method %))
                                  (remove #(str/includes? (:path %) "/_doc/")
                                          @(:requests server)))))))))))

(deftest a-worker-looks-again-before-building
  (add-post! "Bread")
  (let [first-look? (atom true)]
    (with-server (fn [request]
                   (if (and (str/includes? (:path request) "/_alias/")
                            (compare-and-set! first-look? true false))
                     ;; No index yet, but another worker builds one before this
                     ;; answer arrives
                     (do (rebuild!) {:status 404 :body {}})
                     (test-elastic/forward request)))
      (fn [server]
        (with-worker (elastic-at (:url server)) short-waits
          #(is (wait-until 10000 (comp empty? rows))))
        (is (not-any? (fn [{:keys [method path]}]
                        (and (= "PUT" method) (not (str/includes? path "/_doc/"))))
                      @(:requests server)))))
    (is (= [true] (map :live? (indexes))))))

;; Stopping

(defn worker-running? [system]
  (.isAlive ^Thread (:thread (::main/search-worker system))))

(defn ask-over-http
  "Starts a search and doesn't wait for the answer."
  [system]
  (let [port (.getLocalPort (first (.getConnectors (::main/server system))))]
    (future (try (slurp (str "http://127.0.0.1:" port "/api/search?q=bread"))
                 (catch java.io.IOException _ nil)))))

(deftest stopping-while-elasticsearch-is-silent
  (rebuild!)
  (add-post! "Bread")
  ;; Answers about the alias, so that the worker goes on to write the post
  (with-server #(if (str/includes? (:path %) "/_alias/") (test-elastic/forward %) :never)
    (fn [server]
      (let [system (ig/init (system-config (:url server)))]
        (is (wait-until 5000 #(asked-for? server "/_doc/")))
        (ask-over-http system)
        (is (wait-until 5000 #(asked-for? server "/_search")))
        (is (< (milliseconds #(ig/halt! system)) 4000))
        (is (not (worker-running? system))))))
  (is (= [1] (map :subject-id (rows))))
  (with-worker test-db/elastic usual-waits
    #(is (wait-until 10000 (fn [] (= ["Bread"] (found "bread")))))))

(deftest stopping-during-a-rebuild
  (add-post! "Bread")
  (with-server #(if (str/includes? (:path %) "/_bulk") :never (test-elastic/forward %))
    (fn [server]
      (let [system (ig/init (system-config (:url server)))]
        (is (wait-until 5000 #(asked-for? server "/_bulk")))
        (is (< (milliseconds #(ig/halt! system)) 4000))
        (is (not (worker-running? system)))
        (is (not (asked-for? server "/_aliases"))))))
  (is (= [1] (map :subject-id (rows))))
  (with-worker test-db/elastic usual-waits
    #(is (wait-until 10000 (fn [] (= ["Bread"] (found "bread")))))))

(deftest stopping-between-batches
  (dotimes [n 250] (add-post! (str "Bread " n)))
  (let [released (promise)]
    (with-server (holding "/_bulk" released)
      (fn [server]
        (let [worker (search/start-worker! (test-db/connection)
                                           (elastic-at (:url server)) short-waits)]
          (is (wait-until 5000 #(asked-for? server "/_bulk")))
          ;; Without the interrupt, so only the check between batches can stop it
          (deliver (:stop worker) true)
          (deliver released true)
          (.join ^Thread (:thread worker) 5000)
          (is (= 1 (count (filter #(str/includes? (:path %) "/_bulk")
                                  @(:requests server))))))))))

;; The tests themselves

(deftest each-copy-has-its-own-search
  (is (re-matches #"readit_test_[0-9a-f]{8}" (:alias test-db/elastic)))
  (is (re-matches #"readit_e2e_[0-9a-f]{8}" e2e-server/search-alias))
  (testing "and starts it from nothing"
    (add-post! "Bread")
    (rebuild!)
    (test-db/empty-tables #())
    (is (empty? (indexes)))
    (is (= 503 (:status (find-page "bread")))))
  (testing "also for browser tests"
    ;; Only pretends to delete, because browser tests may be running now
    (let [deleted (atom [])]
      (with-redefs [test-db/create-database! #(swap! deleted conj %)
                    test-db/delete-search-indexes! #(swap! deleted conj (:alias %))]
        (e2e-server/clear-old-data!))
      (is (= [e2e-server/database e2e-server/search-alias] @deleted)))))
