(ns readit.threads
  "Comments ready to show, with names and the reader's own votes. See decision 0010."
  (:require [readit.comments :as comments]
            [readit.content :as content]
            [readit.extras :refer [load-extras]]
            [readit.identity :as identity]
            [readit.threads.picking :as picking]
            [readit.voting :as voting]))

(defn- to-show [{:keys [id body author-id] :as comment} authors votes hidden-replies]
  {:id id
   :parent-id (:parent-id comment)
   :author (when body (get authors author-id))
   :body body
   :deleted (nil? body)
   :score (- (:upvotes comment) (:downvotes comment))
   :my-vote (get votes id "none")
   :created-at (str (:created-at comment))
   :hidden-replies (get hidden-replies id 0)})

(defn- add-extras [db reader-id hidden-replies comments]
  (let [authors (load-extras "author names"
                             #(identity/usernames db (map :author-id comments)))
        votes (load-extras "the reader's votes"
                           #(voting/comment-votes-by db reader-id (map :id comments)))]
    (mapv #(to-show % authors votes hidden-replies) comments)))

(defn show-comment
  "One comment that has no replies yet."
  [db reader-id comment]
  (first (add-extras db reader-id {} [comment])))

(defn page
  "Part of a post's comments, or nil if there is no such post or parent. `reader-id`
  is nil when nobody is logged in."
  [db reader-id post-id {:keys [parent] :as options}]
  (when (content/get-post db post-id)
    (let [outline (comments/outline db post-id)]
      (when (or (nil? parent) (some #(= parent (:id %)) outline))
        (let [{:keys [ids hidden-replies hidden]} (picking/pick outline options)
              found (comments/by-id db ids)]
          {:comments (add-extras db reader-id hidden-replies (map found ids))
           :hidden hidden})))))
