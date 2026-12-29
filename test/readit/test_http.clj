(ns readit.test-http
  "Sends requests through the whole app to the test database."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [readit.test-db :as test-db]
            [readit.web.app :as app]))

(def password "correct horse battery")

(defn- test-app []
  (app/app {:db (test-db/connection)
            :elastic test-db/elastic
            :secure-cookies? false
            :version "test"}))

(defn send-raw
  "Pass `app` to use another one than the usual."
  [method uri {:keys [app cookie body query content-type]}]
  (let [app (or app (test-app))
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

(defn vote [cookie post-id direction]
  (send-request :put (str "/api/posts/" post-id "/vote")
                {:cookie cookie :json {:direction direction}}))
