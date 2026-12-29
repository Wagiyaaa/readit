(ns readit.search.index
  "The search index: a copy of every post's title and text in Elasticsearch.

  The alias is a name that points to the index in use. The index itself is called
  after the alias and the time it was made, such as readit-1798502400000."
  (:require [jsonista.core :as json]
            [readit.search.elastic :as elastic])
  (:import (java.util.regex Pattern)))

(def ^:private settings
  (let [text {:type "text" :analyzer "post_text"}]
    {:settings {:number_of_shards 1
                :number_of_replicas 0
                ;; New posts can be found after at most this long
                :refresh_interval "1s"
                ;; Treats "loaf" and "loaves" alike. It keeps small words such as
                ;; "the", because every word of a search must match.
                :analysis {:analyzer {:post_text {:type "english"
                                                  :stopwords "_none_"}}}}
     :mappings {:dynamic "strict"
                :properties {:id {:type "long"} :title text :body text}}}))

(defn alias-exists?
  "Only a 404 means that it is missing. Any other failure throws."
  [{:keys [alias request-ms] :as elastic}]
  (let [response (elastic/send! elastic {:method "GET"
                                         :path (str "/_alias/" alias)
                                         :timeout-ms request-ms})]
    (cond
      (elastic/success? response) true
      (= 404 (:status response)) false
      :else (throw (ex-info "Couldn't look up the search alias" response)))))

(defn- our-index?
  "Another copy's names can start the same way, such as readit-test-1798502400000."
  [alias index-name]
  (re-matches (re-pattern (str (Pattern/quote alias) "-\\d{13}")) index-name))

(defn list-indexes
  "This alias's indexes, as {:name ... :live? ...}. The alias points to a live one."
  [{:keys [alias rebuild-request-ms] :as elastic}]
  (let [{:keys [body]} (elastic/send-ok! elastic {:method "GET"
                                                  :path (str "/" alias "-*/_alias")
                                                  :timeout-ms rebuild-request-ms})]
    (for [[index-name {:strs [aliases]}] body
          :when (our-index? alias index-name)]
      {:name index-name :live? (contains? aliases alias)})))

(defn delete! [{:keys [rebuild-request-ms] :as elastic} index-name]
  (elastic/send-ok! elastic {:method "DELETE"
                             :path (str "/" index-name)
                             :timeout-ms rebuild-request-ms}))

(defn delete-unused!
  "Deletes this alias's indexes that it doesn't point to."
  [elastic]
  (doseq [{:keys [name live?]} (list-indexes elastic)
          :when (not live?)]
    (delete! elastic name)))

(defn create!
  "Makes an empty index that nothing points to yet. Returns its name."
  [{:keys [alias rebuild-request-ms] :as elastic}]
  (let [index-name (str alias "-" (System/currentTimeMillis))]
    (elastic/send-ok! elastic {:method "PUT"
                               :path (str "/" index-name)
                               :body (json/write-value-as-string settings)
                               :timeout-ms rebuild-request-ms})
    index-name))

(defn- document [post]
  (select-keys post [:id :title :body]))

(defn save-post!
  "Adds the post to the index in use, or replaces it. Returns the HTTP status."
  [{:keys [alias request-ms] :as elastic} post]
  (:status (elastic/send! elastic {:method "PUT"
                                   :path (str "/" alias "/_doc/" (:id post)
                                              "?require_alias=true")
                                   :body (json/write-value-as-string (document post))
                                   :timeout-ms request-ms})))

(defn save-posts!
  "Adds many posts to one index. Returns the ids of those that failed."
  [{:keys [rebuild-request-ms] :as elastic} index-name posts]
  (let [lines (mapcat (fn [post] [{:index {:_id (str (:id post))}} (document post)])
                      posts)
        {:keys [body]} (elastic/send-ok! elastic {:method "POST"
                                                  :path (str "/" index-name "/_bulk")
                                                  :body (elastic/json-lines lines)
                                                  :timeout-ms rebuild-request-ms})
        statuses (map #(get-in % ["index" "status"]) (body "items"))]
    (for [[post status] (map vector posts statuses)
          :when (not (elastic/success? {:status status}))]
      (:id post))))

(defn refresh!
  "Makes everything written so far findable at once."
  [{:keys [rebuild-request-ms] :as elastic} index-name]
  (elastic/send-ok! elastic {:method "POST"
                             :path (str "/" index-name "/_refresh")
                             :timeout-ms rebuild-request-ms}))

(defn switch-alias!
  "Points the alias to `index-name` and away from any other, in one step."
  [{:keys [alias rebuild-request-ms] :as elastic} index-name]
  (let [old (map :name (filter :live? (list-indexes elastic)))
        actions (concat (for [name old] {:remove {:index name :alias alias}})
                        [{:add {:index index-name :alias alias}}])]
    ;; Elasticsearch gives up before we do, so it can't switch after we stopped
    ;; waiting and let go of the lock
    (elastic/send-ok! elastic {:method "POST"
                               :path "/_aliases?master_timeout=10s&timeout=10s"
                               :body (json/write-value-as-string {:actions actions})
                               :timeout-ms rebuild-request-ms})))
