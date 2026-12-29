(ns readit.web.health-test
  (:require [clojure.test :refer [deftest is]]
            [readit.web.health :as health]))

(deftest reports-the-running-version
  (let [handler (health/handler "abc123")]
    (is (= {:status 200 :body "abc123"}
           (select-keys (handler {:uri "/health"}) [:status :body])))
    (is (= 404 (:status (handler {:uri "/other"}))))))
