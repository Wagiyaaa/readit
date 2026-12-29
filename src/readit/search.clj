(ns readit.search
  "Finding posts by their words. Other modules may use only this namespace.
  See decision 0011."
  (:require [readit.content :as content]
            [readit.feed :as feed]
            [readit.search.elastic :as elastic]
            [readit.search.matches :as matches]
            [readit.search.rebuild :as rebuild]
            [readit.search.worker :as worker])
  (:import (java.net.http HttpClient)))

(def page-size 25)

(defn connect
  "`options` has the :url of Elasticsearch and the :alias to use. This sends
  nothing yet, so it also works while Elasticsearch is down."
  [options]
  (merge {:http (elastic/http-client)
          ;; How long to wait for an answer, in milliseconds
          :request-ms 2000
          :rebuild-request-ms 30000}
         options))

(defn disconnect! [{:keys [http]}]
  (.shutdownNow ^HttpClient http))

(defn page
  "One page of the posts that match `q`, or nil if Elasticsearch can't answer."
  [db elastic reader-id {:keys [q page]}]
  (when-let [text-scores (matches/text-scores elastic q)]
    (let [posts (matches/in-order (content/get-posts db (keys text-scores)) text-scores)
          earlier (* page-size (dec page))]
      {:posts (feed/show-posts db reader-id (->> posts (drop earlier) (take page-size)))
       :next-page (when (< (+ earlier page-size) (count posts))
                    (inc page))})))

(defn rebuild!
  "Makes a new index from the posts in Postgres."
  [db elastic]
  (rebuild/rebuild! db elastic content/post-saved))

(defn start-worker!
  "Keeps the index up to date until `stop-worker!`. `waits` replaces some of the
  usual waiting times."
  [db elastic waits]
  (worker/start! {:db db
                  :elastic elastic
                  :topic content/post-saved
                  :waits (merge worker/default-waits waits)}))

(defn stop-worker! [worker]
  (worker/stop! worker))
