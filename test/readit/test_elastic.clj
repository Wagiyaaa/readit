(ns readit.test-elastic
  "Stands between the app and Elasticsearch, so that tests can make it fail."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [readit.search.elastic :as elastic]
            [readit.test-db :as test-db])
  (:import (com.sun.net.httpserver HttpExchange HttpHandler HttpServer)
           (java.net InetSocketAddress ServerSocket)
           (java.util.concurrent Executors)))

(defn unused-port
  "A port where nothing listens."
  []
  (with-open [socket (ServerSocket. 0)]
    (.getLocalPort socket)))

(defn forward
  "Passes the request on to the real Elasticsearch."
  [request]
  (elastic/send! {:http (:http test-db/elastic) :url test-db/elastic-url}
                 (assoc request :timeout-ms 30000)))

(defn- answer!
  "With `cut-short?`, promises more than it sends and leaves the reader waiting."
  [^HttpExchange exchange {:keys [status body cut-short?]}]
  (let [bytes (.getBytes (json/write-value-as-string body) "UTF-8")
        out (.getResponseBody exchange)]
    (.sendResponseHeaders exchange status (cond-> (count bytes) cut-short? inc))
    (.write out bytes)
    (if cut-short? (.flush out) (.close out))))

(defn- read-request [^HttpExchange exchange]
  (let [body (slurp (.getRequestBody exchange))]
    {:method (.getRequestMethod exchange)
     :path (str (.getRequestURI exchange))
     :body (when (seq body) body)}))

(defn start!
  "Answers each request with what `respond` returns for it. Never answers if that
  is :never. `requests` holds everything that was asked."
  ([respond] (start! respond 0))
  ([respond port]
   (let [requests (atom [])
         server (HttpServer/create (InetSocketAddress. "127.0.0.1" (int port)) 0)
         threads (Executors/newCachedThreadPool)]
     (.createContext server "/"
                     (reify HttpHandler
                       (handle [_ exchange]
                         (let [request (read-request exchange)]
                           (swap! requests conj (assoc request :at (System/currentTimeMillis)))
                           (let [response (respond request)]
                             (when-not (= :never response)
                               (answer! exchange response)))))))
     (.setExecutor server threads)
     (.start server)
     {:url (str "http://127.0.0.1:" (.getPort (.getAddress server)))
      :requests requests
      :stop (fn []
              (.stop server 0)
              (.shutdownNow threads))})))

(defn write-to?
  "Is this the worker writing one post?"
  [{:keys [method path]} post-id]
  (and (= "PUT" method) (str/includes? path (str "/_doc/" post-id "?"))))

(defn- without-post
  "The lines of a bulk request, two for each post, without those of one post."
  [body post-id]
  (->> (str/split-lines body)
       (partition 2)
       (remove (fn [[action _]]
                 (= (str post-id) (get-in (json/read-value action) ["index" "_id"]))))
       (apply concat)))

(defn- refuse-in-bulk [request post-id status]
  (let [lines (without-post (:body request) post-id)
        refusal {"index" {"_id" (str post-id) "status" status "error" {}}}
        response (if (empty? lines)
                   {:status 200 :body {"items" []}}
                   (forward (assoc request :body (str (str/join "\n" lines) "\n"))))
        ids (->> (str/split-lines (:body request))
                 (take-nth 2)
                 (map #(get-in (json/read-value %) ["index" "_id"])))
        by-id (into {} (map (juxt #(get-in % ["index" "_id"]) identity))
                    (get-in response [:body "items"]))]
    ;; One answer for each post, in the order they were sent
    (assoc-in response [:body "items"] (map #(by-id % refusal) ids))))

(defn refusing
  "Answers as Elasticsearch does, but always fails to write one post."
  [post-id status]
  (fn [request]
    (cond
      (write-to? request post-id) {:status status :body {}}
      (str/ends-with? (:path request) "/_bulk") (refuse-in-bulk request post-id status)
      :else (forward request))))
