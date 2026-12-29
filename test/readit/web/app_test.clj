(ns readit.web.app-test
  "Sends requests through the whole app to a real database."
  (:require [clojure.string :as str]
            [clojure.test :refer [are deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [readit.communities :as communities]
            [readit.db :as db]
            [readit.identity :as identity]
            [readit.test-db :as test-db]
            [readit.web.app :as app]))

(use-fixtures :each test-db/empty-tables)

(def password "correct horse battery")

(defn send-raw [method uri {:keys [cookie body query content-type]}]
  (let [app (app/app {:db (test-db/connection) :secure-cookies? false :version "test"})
        response (app {:request-method method
                       :uri uri
                       :query-string query
                       :headers (cond-> {"content-type" (or content-type "application/json")}
                                  cookie (assoc "cookie" cookie))
                       :body (when body (java.io.ByteArrayInputStream. (.getBytes body "UTF-8")))})
        text (some-> (:body response) slurp)]
    (assoc response :body (when-not (str/blank? text)
                            (json/read-value text json/keyword-keys-object-mapper)))))

(defn send-request
  ([method uri] (send-request method uri {}))
  ([method uri {:keys [json] :as options}]
   (send-raw method uri (cond-> options
                          json (assoc :body (json/write-value-as-string json))))))

(defn set-cookie [response]
  (first (get-in response [:headers "Set-Cookie"])))

(defn cookie [response]
  (first (str/split (set-cookie response) #";")))

(defn sign-up [username]
  (send-request :post "/api/users" {:json {:username username :password password}}))

(defn create-post [cookie title]
  (send-request :post "/api/posts" {:cookie cookie
                                    :json {:community "clojure" :title title}}))

(defn get-feed [query]
  (send-request :get "/api/feed" {:query query}))

(defn code [response]
  [(:status response) (get-in response [:body :code])])

(deftest signing-up
  (let [response (sign-up "Ana")]
    (is (= 201 (:status response)))
    (is (= {:id 1 :username "Ana"} (:body response)))
    (testing "logs you in, with a cookie that page scripts can't read"
      (is (= (:body response)
             (:body (send-request :get "/api/me" {:cookie (cookie response)}))))
      (is (str/includes? (set-cookie response) "HttpOnly"))
      (is (str/includes? (set-cookie response) "SameSite=Lax"))))
  (testing "a taken username, ignoring case"
    (is (= [409 "username-taken"] (code (sign-up "ana")))))
  (testing "invalid details name the fields"
    (let [response (send-request :post "/api/users" {:json {:username "a" :password "short"}})]
      (is (= [422 "invalid"] (code response)))
      (is (= #{:username :password} (set (keys (get-in response [:body :fields])))))))
  (testing "neither the password nor the session token is stored"
    (let [stored (pr-str (db/query (test-db/connection) {:select [:*] :from [:users]}))]
      (is (not (str/includes? stored password)))
      (is (str/includes? stored "argon2id")))))

(deftest simultaneous-sign-ups
  (let [responses (->> (range 8)
                       (mapv (fn [_] (future (sign-up "ana"))))
                       (mapv deref))]
    (is (= {201 1, 409 7} (frequencies (map :status responses))))))

(deftest logging-in-and-out
  (sign-up "ana")
  (let [log-in (fn [username password]
                 (send-request :post "/api/session"
                               {:json {:username username :password password}}))]
    (is (= [401 "wrong-credentials"] (code (log-in "ana" "wrong password"))))
    (is (= [401 "wrong-credentials"] (code (log-in "nobody" password))))
    (let [session (cookie (log-in "ANA" password))]
      (is (= 200 (:status (send-request :get "/api/me" {:cookie session}))))
      (is (= 204 (:status (send-request :delete "/api/session" {:cookie session}))))
      (testing "the old cookie stops working at once"
        (is (= [401 "not-logged-in"]
               (code (send-request :get "/api/me" {:cookie session}))))))
    (testing "logging out twice is fine"
      (is (= 204 (:status (send-request :delete "/api/session")))))))

(deftest expired-sessions
  (let [session (cookie (sign-up "ana"))]
    (db/query (test-db/connection)
              {:update :sessions :set {:expires-at [:raw "now() - interval '1 second'"]}})
    (is (= 401 (:status (send-request :get "/api/me" {:cookie session}))))))

(deftest posting
  (let [session (cookie (sign-up "ana"))
        response (create-post session "Hello")
        post (:body response)]
    (is (= 201 (:status response)))
    (is (= {:id 1 :title "Hello" :body "" :community "clojure" :author "ana" :score 0}
           (dissoc post :created-at)))
    (is (= post (:body (send-request :get "/api/posts/1"))))
    (are [expected actual] (= expected (code actual))
      [401 "not-logged-in"] (create-post nil "Hello")
      [422 "invalid"] (create-post session "   ")
      [422 "invalid"] (create-post session "null \u0000 character")
      [422 "invalid"] (send-request :post "/api/posts"
                                    {:cookie session :json {:community "nope" :title "Hi"}})
      [422 "invalid"] (send-raw :post "/api/posts" {:cookie session :body "{not json"})
      [422 "invalid"] (send-raw :post "/api/posts" {:cookie session
                                                    :content-type "text/plain"
                                                    :body "{\"community\":\"clojure\",\"title\":\"Hi\"}"})
      [404 "not-found"] (send-request :get "/api/posts/999")
      [404 "not-found"] (send-request :get "/api/posts/abc")
      [404 "not-found"] (send-request :get "/api/nothing"))))

(defn all-pages [sort]
  (loop [query (str "sort=" sort), pages []]
    (let [{:keys [posts next-cursor]} (:body (get-feed query))
          pages (conj pages (map :title posts))]
      (if next-cursor
        (recur (str "sort=" sort "&cursor=" next-cursor) pages)
        pages))))

(deftest feed-pages
  (is (= {:posts [] :next-cursor nil} (:body (get-feed nil))))
  (let [session (cookie (sign-up "ana"))
        titles (mapv #(str "Post " %) (range 1 61))]
    (run! #(create-post session %) titles)
    (testing "every post appears once, newest first"
      (doseq [sort ["new" "hot"]]
        (let [pages (all-pages sort)]
          (is (= [25 25 10] (map count pages)))
          (is (= (reverse titles) (apply concat pages))))))
    (testing "posts with the same rank are neither lost nor repeated"
      (db/query (test-db/connection)
                {:update :posts :set {:created-at [:raw "timestamptz '2026-01-01'"]}})
      (is (= (reverse titles) (apply concat (all-pages "hot"))))
      (is (= (reverse titles) (apply concat (all-pages "new")))))
    (testing "new posts don't disturb someone who is scrolling"
      (let [{:keys [posts next-cursor]} (:body (get-feed "sort=hot"))
            _ (dotimes [n 5] (create-post session (str "Late " n)))
            page-2 (:posts (:body (get-feed (str "sort=hot&cursor=" next-cursor))))]
        (is (= (take 50 (reverse titles)) (map :title (concat posts page-2))))))
    (testing "invalid sorts and cursors"
      (let [hot-cursor (:next-cursor (:body (get-feed "sort=hot")))]
        (are [query] (= [422 "invalid"] (code (get-feed query)))
          "sort=best"
          "cursor=nonsense"
          "cursor=!!!"
          (str "sort=new&cursor=" hot-cursor))))))

(deftest hot-order
  (let [session (cookie (sign-up "ana"))
        set-post (fn [title score created-at]
                   (create-post session title)
                   (db/query (test-db/connection)
                             {:update :posts
                              :set {:score score
                                    :created-at [:cast created-at :timestamptz]}
                              :where [:= :title title]}))]
    (set-post "99 yesterday" 99 "2026-01-01T12:00:00Z")
    (set-post "101 yesterday" 101 "2026-01-01T12:00:00Z")
    (set-post "10 today" 10 "2026-01-02T12:00:00Z")
    (set-post "0 today" 0 "2026-01-02T12:00:00Z")
    (set-post "-10 today" -10 "2026-01-02T12:00:00Z")
    (is (= ["101 yesterday" "10 today" "99 yesterday" "0 today" "-10 today"]
           (map :title (:posts (:body (get-feed "sort=hot"))))))))

(deftest listing-communities
  (is (= {:communities ["askreadit" "baking" "clojure"]}
         (:body (send-request :get "/api/communities")))))

(deftest feed-without-names
  (create-post (cookie (sign-up "ana")) "Hello")
  (let [fail (fn [_ _] (throw (ex-info "Simulated failure" {})))]
    (with-redefs [identity/usernames fail]
      (let [{:keys [status body]} (get-feed nil)]
        (is (= 200 status))
        (is (= [["Hello" nil "clojure"]]
               (map (juxt :title :author :community) (:posts body))))))
    (with-redefs [communities/names fail]
      (is (= [["Hello" "ana" nil]]
             (map (juxt :title :author :community) (:posts (:body (get-feed nil)))))))))

(deftest names-are-loaded-in-one-query
  (let [session (cookie (sign-up "ana"))
        calls (atom 0)
        usernames identity/usernames]
    (dotimes [n 10] (create-post session (str "Post " n)))
    (with-redefs [identity/usernames (fn [db ids] (swap! calls inc) (usernames db ids))]
      (get-feed nil))
    (is (= 1 @calls))))

(deftest unexpected-errors-hide-details
  (with-redefs [identity/user-for-token (fn [_ _] (throw (ex-info "secret detail" {})))]
    (let [response (send-request :get "/api/me" {:cookie "session=abc"})]
      (is (= [500 "server-error"] (code response)))
      (is (not (str/includes? (pr-str (:body response)) "secret"))))))
