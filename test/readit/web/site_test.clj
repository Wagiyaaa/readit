(ns readit.web.site-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [readit.web.app :as app]
            [readit.web.site :as site]
            [ring.util.response :as response]))

(def files {"index.html" "the page", "/assets/app-abc.js" "a script"})

(defn send-request [method uri]
  ;; Pretend these files were built, so the test doesn't need npm
  (with-redefs [response/resource-response
                (fn [path _] (some-> (files path) response/response))]
    ((app/app {:db nil :version "test"}) {:request-method method :uri uri})))

(deftest serving-the-page
  (testing "every page address gets the same HTML"
    (doseq [uri ["/" "/posts/1" "/login"]]
      (let [{:keys [status body headers]} (send-request :get uri)]
        (is (= [200 "the page" "text/html"] [status body (get headers "Content-Type")]))
        (is (= "no-cache" (get headers "Cache-Control"))))))
  (testing "built files are cached for good"
    (is (str/includes? (get-in (send-request :get "/assets/app-abc.js")
                               [:headers "Cache-Control"])
                       "immutable")))
  (testing "missing files and API addresses don't get the page"
    (is (= 404 (:status (send-request :get "/assets/gone.js"))))
    (is (= 404 (:status (send-request :get "/favicon.ico"))))
    (is (= "application/json; charset=utf-8"
           (get-in (send-request :get "/api/nothing") [:headers "Content-Type"]))))
  (testing "wrong methods"
    (is (= 405 (:status (send-request :delete "/api/feed"))))))

(deftest security-headers
  (doseq [uri ["/" "/health"]]
    (is (= "nosniff" (get-in (send-request :get uri) [:headers "X-Content-Type-Options"])))))

(deftest files-outside-public-are-private
  (is (nil? (#'site/file "/../simplelogger.properties" "no-cache"))))
