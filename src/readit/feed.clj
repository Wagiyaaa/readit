(ns readit.feed
  "Posts ready to show, with names and the reader's own votes."
  (:require [clojure.tools.logging :as log]
            [readit.communities :as communities]
            [readit.content :as content]
            [readit.feed.cursor :as cursor]
            [readit.identity :as identity]
            [readit.voting :as voting]))

(def page-size 25)

(defn- load-extras
  "Posts are still worth showing without these. See decision 0008."
  [what load]
  (try
    (load)
    (catch Exception e
      (log/error e "Showing posts without" what)
      {})))

(defn- add-extras [db reader-id posts]
  (let [authors (load-extras "author names"
                             #(identity/usernames db (map :author-id posts)))
        communities (load-extras "community names"
                                 #(communities/names db (map :community-id posts)))
        votes (load-extras "the reader's votes"
                           #(voting/votes-by db reader-id (map :id posts)))]
    (for [post posts]
      (-> (select-keys post [:id :title :body :score])
          (assoc :author (get authors (:author-id post))
                 :community (get communities (:community-id post))
                 :my-vote (get votes (:id post) "none")
                 :created-at (str (:created-at post)))))))

(defn show-posts
  "Prepares `posts` to show, in the same order. `reader-id` is nil when nobody is
  logged in."
  [db reader-id posts]
  (vec (add-extras db reader-id posts)))

(defn show-post [db reader-id post]
  (first (show-posts db reader-id [post])))

(defn page
  "One page of the feed, or nil if `cursor-text` isn't valid."
  [db reader-id {:keys [sort] cursor-text :cursor}]
  (let [after (when cursor-text (cursor/decode sort cursor-text))]
    (when (or after (nil? cursor-text))
      ;; One extra post tells us whether there is another page
      (let [found (content/list-posts db {:sort sort :after after :limit (inc page-size)})
            posts (take page-size found)]
        {:posts (show-posts db reader-id posts)
         :next-cursor (when (> (count found) page-size)
                        (cursor/encode sort (last posts)))}))))
