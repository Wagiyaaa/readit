(ns readit.web.site
  "Serves the web page: the files Vite built from web/."
  (:require [clojure.string :as str]
            [muuntaja.core :as muuntaja]
            [readit.web.responses :as responses]
            [reitit.core :as reitit]
            [ring.util.mime-type :as mime-type]
            [ring.util.response :as response]))

(defn- file [path cache-control]
  (some-> (response/resource-response path {:root "public"})
          (response/content-type (mime-type/ext-mime-type path))
          (response/header "Cache-Control" cache-control)))

(defn- page-response [uri]
  (cond
    ;; Vite puts a hash of the contents in these names, so they never change
    (str/starts-with? uri "/assets/") (file uri "public, max-age=31536000, immutable")
    (re-find #"\.\w+$" uri) (file uri "no-cache")
    ;; Any other address, such as /posts/1, is a page that React shows
    :else (file "index.html" "no-cache")))

(defn handler
  "Answers requests that no API route matched."
  [json-format]
  (fn [{:keys [uri request-method] ::reitit/keys [match]}]
    (cond
      ;; The address exists but not for this method. Reitit answers 405.
      match nil

      (or (= "/api" uri) (str/starts-with? uri "/api/"))
      (muuntaja/format-response json-format {} responses/not-found)

      (#{:get :head} request-method)
      (cond-> (or (page-response uri)
                  {:status 404 :headers {"Content-Type" "text/plain"} :body "Not found"})
        (= :head request-method) (assoc :body nil)))))

(def security-headers
  {;; Only our own scripts and styles run, even if someone injects others
   "Content-Security-Policy" (str "default-src 'self'; img-src 'self' data:; "
                                  "object-src 'none'; base-uri 'none'; "
                                  "form-action 'self'; frame-ancestors 'none'")
   "X-Content-Type-Options" "nosniff"
   "Referrer-Policy" "same-origin"})

(defn wrap-security-headers [handler]
  (fn [request]
    (some-> (handler request)
            (update :headers #(merge security-headers %)))))
