(ns readit.search.matches
  "Finds the posts that match a search, and puts them in order."
  (:require [clojure.string :as str]
            [clojure.tools.logging :as log]
            [jsonista.core :as json]
            [readit.search.elastic :as elastic]))

(def ^:private limit 100)

(defn words
  "Splits on spaces, and on symbols except those that can be inside a word, as in
  don't, node.js and snake_case."
  [text]
  (remove str/blank? (distinct (str/split text #"[\s\p{Punct}&&[^'.:_]]+"))))

(defn- in-title-or-body [text options]
  {:multi_match (merge {:query text
                        :fields ["title^3" "body"]
                        ;; Adds up the title's score and the text's score
                        :type "most_fields"
                        ;; 1 mistake in words of 3 to 5 letters, 2 in longer ones
                        :fuzziness "AUTO"
                        ;; How many similar words to try. With many more, a long
                        ;; search is refused for being too large.
                        :max_expansions 10}
                       options)})

(defn- search-body
  "`must` decides the score. `filter` doesn't change it, but every word has to
  match somewhere. A word that is only symbols has nothing to match, so it is
  ignored."
  [text]
  {:size limit
   :_source false
   :query {:bool {:must (in-title-or-body text {})
                  :filter (for [word (words text)]
                            (in-title-or-body word {:operator "and"
                                                    :zero_terms_query "all"}))}}
   ;; Always the same 100, even when many score the same
   :sort [{:_score "desc"} {:id "desc"}]})

(defn text-scores
  "A map from post id to text score for the best matches, or nil if Elasticsearch
  can't answer."
  [{:keys [alias request-ms] :as elastic} text]
  (try
    (let [{:keys [body]} (elastic/send-ok!
                          elastic
                          {:method "POST"
                           :path (str "/" alias "/_search?allow_partial_search_results=false")
                           :body (json/write-value-as-string (search-body text))
                           :timeout-ms request-ms})]
      (into {} (for [{:strs [_id _score]} (get-in body ["hits" "hits"])]
                 [(parse-long _id) _score])))
    (catch Exception e
      (log/warn "Search is unavailable:" (elastic/reason e))
      nil)))

(defn adjusted-score
  "Votes raise or lower the text score. See decision 0011."
  [text-score points]
  (* text-score
     (+ 1 (* 0.2 (Long/signum points) (Math/log10 (max (abs points) 1))))))

(defn in-order
  "The best post first. Of two equally good posts, the newer comes first."
  [posts text-scores]
  (let [rank (fn [{:keys [id score created-at]}]
               [(adjusted-score (text-scores id) score) created-at id])]
    (sort-by rank #(compare %2 %1) posts)))
