(ns readit.feed
  "Posts ready to show, with their authors' and communities' names."
  (:require [clojure.tools.logging :as log]
            [readit.communities :as communities]
            [readit.content :as content]
            [readit.feed.cursor :as cursor]
            [readit.identity :as identity]))

(def page-size 25)

(defn- load-names
  "Posts are still worth showing without names. See decision 0008."
  [what load db ids]
  (try
    (load db ids)
    (catch Exception e
      (log/error e "Showing posts without" what)
      {})))

(defn- add-names [db posts]
  (let [authors (load-names "author names" identity/usernames
                            db (map :author-id posts))
        communities (load-names "community names" communities/names
                                db (map :community-id posts))]
    (for [post posts]
      (-> (select-keys post [:id :title :body :score])
          (assoc :author (get authors (:author-id post))
                 :community (get communities (:community-id post))
                 :created-at (str (:created-at post)))))))

(defn show-post [db post]
  (first (add-names db [post])))

(defn page
  "One page of the feed, or nil if `cursor-text` isn't valid."
  [db {:keys [sort] cursor-text :cursor}]
  (let [after (when cursor-text (cursor/decode sort cursor-text))]
    (when (or after (nil? cursor-text))
      ;; One extra post tells us whether there is another page
      (let [found (content/list-posts db {:sort sort :after after :limit (inc page-size)})
            posts (take page-size found)]
        {:posts (vec (add-names db posts))
         :next-cursor (when (> (count found) page-size)
                        (cursor/encode sort (last posts)))}))))
