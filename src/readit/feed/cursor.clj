(ns readit.feed.cursor
  "The bookmark between pages: the sort, rank and id of the last post seen."
  (:require [clojure.string :as str]
            [readit.content :as content])
  (:import (java.time Instant)
           (java.util Base64)))

(defn encode [sort post]
  (let [text (str/join "|" [sort (get post (content/sort-columns sort)) (:id post)])]
    (.encodeToString (.withoutPadding (Base64/getUrlEncoder)) (.getBytes text "UTF-8"))))

(defn- parse-value [sort text]
  (case sort
    "hot" (let [rank (parse-double text)]
            (when (and rank (Double/isFinite rank)) rank))
    "new" (Instant/parse text)))

(defn decode
  "Returns {:value ... :id ...}, or nil if `cursor` isn't one we made for `sort`."
  [sort cursor]
  (try
    (let [text (String. (.decode (Base64/getUrlDecoder) ^String cursor) "UTF-8")
          [cursor-sort value id] (str/split text #"\|" -1)
          value (when (and value (= sort cursor-sort)) (parse-value sort value))
          id (some-> id parse-long)]
      (when (and value id)
        {:value value :id id}))
    ;; Not Base64, or not a date
    (catch IllegalArgumentException _ nil)
    (catch java.time.DateTimeException _ nil)))
