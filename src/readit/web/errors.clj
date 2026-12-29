(ns readit.web.errors
  "Turns exceptions into the API's error responses."
  (:require [clojure.tools.logging :as log]
            [malli.error :as malli-error]
            [readit.web.responses :as responses]
            [reitit.coercion :as coercion]
            [reitit.ring.middleware.exception :as exception])
  (:import (java.sql SQLException)))

(defn- problems
  "Malli's messages by field name, such as {\"title\" [\"Must not be blank\"]}."
  [explanation]
  (let [messages (malli-error/humanize explanation)]
    (if (map? messages)
      (update-vals (update-keys messages name)
                   #(if (sequential? %) (mapv str %) [(str %)]))
      {})))

(defn- invalid-request [e _]
  (let [{:keys [in] :as data} (ex-data e)]
    (if (= [:request :path-params] in)
      responses/not-found ; /posts/abc
      (responses/invalid (problems data)))))

(defn- invalid-json [_ _]
  (responses/error 422 "invalid" "The request body isn't valid JSON."))

(defn- server-error [e request]
  (log/error e "Failed:" (:request-method request) (:uri request))
  (responses/error 500 "server-error" "Something went wrong."))

(defn- database-error [e request]
  ;; Postgres can't store the character U+0000 in text
  (if (= "22021" (.getSQLState ^SQLException e))
    (responses/error 422 "invalid" "The request contains an invalid character.")
    (server-error e request)))

(def middleware
  (exception/create-exception-middleware
   {::coercion/request-coercion invalid-request
    :muuntaja/decode invalid-json
    SQLException database-error
    ::exception/default server-error}))
