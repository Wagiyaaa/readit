(ns readit.search.elastic
  "Sends requests to Elasticsearch."
  (:require [clojure.string :as str]
            [jsonista.core :as json])
  (:import (java.net URI)
           (java.net.http HttpClient HttpClient$Version HttpRequest
                          HttpRequest$BodyPublishers HttpResponse
                          HttpResponse$BodyHandlers)
           (java.util.concurrent TimeUnit)))

(defn http-client []
  (-> (HttpClient/newBuilder)
      (.version HttpClient$Version/HTTP_1_1)
      .build))

(defn- http-request ^HttpRequest [url {:keys [method path body]}]
  (let [publisher (if body
                    (HttpRequest$BodyPublishers/ofString body)
                    (HttpRequest$BodyPublishers/noBody))]
    (-> (HttpRequest/newBuilder (URI/create (str url path)))
        (.header "Content-Type" "application/json")
        (.method method publisher)
        .build)))

(defn send!
  "Returns {:status ... :body ...}. Throws if there is no complete answer within
  `timeout-ms`, or if this thread is interrupted while waiting."
  [{:keys [http url]} {:keys [timeout-ms] :as request}]
  (let [answer (.sendAsync ^HttpClient http
                           (http-request url request)
                           (HttpResponse$BodyHandlers/ofString))]
    (try
      (let [^HttpResponse response (.get answer timeout-ms TimeUnit/MILLISECONDS)]
        {:status (.statusCode response)
         :body (json/read-value (.body response))})
      (finally
        ;; Does nothing if the answer has arrived. If not, stops waiting for it.
        (.cancel answer true)))))

(defn success? [{:keys [status]}]
  (<= 200 status 299))

(defn send-ok!
  "Like `send!`, but also throws if Elasticsearch answers with an error."
  [elastic {:keys [method path] :as request}]
  (let [response (send! elastic request)]
    (when-not (success? response)
      (throw (ex-info (str "Elasticsearch answered " (:status response)
                           " to " method " " path)
                      response)))
    response))

(defn reason
  "A short description of what went wrong, for the log."
  [exception]
  (or (ex-message exception) (str (class exception))))

(defn json-lines
  "The format of a bulk request: one JSON value on each line."
  [values]
  (str/join (map #(str (json/write-value-as-string %) "\n") values)))
