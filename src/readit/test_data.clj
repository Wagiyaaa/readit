(ns readit.test-data
  "Fills Readit with made-up people, posts, votes and comments, to try it on a full
  site. Other modules may use only this namespace.

  What to add is worked out by the plain functions in `readit.test-data.*`. Only this
  file touches the database, through the modules that own the tables."
  (:require [next.jdbc :as jdbc]
            [readit.comments :as comments]
            [readit.communities :as communities]
            [readit.content :as content]
            [readit.db :as db]
            [readit.identity :as identity]
            [readit.test-data.people :as people]
            [readit.test-data.posts :as posts]
            [readit.voting :as voting]))

;; An advisory lock, as in `readit.search.lock`, on a number nothing else uses
(def ^:private lock-number 1200)

(defn- wait-for-lock!
  "So that two runs at once can't both find an empty site."
  [tx]
  (db/query-one tx {:select [[[:pg_advisory_xact_lock lock-number]]]}))

(defn- add-people!
  "Returns the ids of those added. A name that somebody already has is skipped."
  [tx amount now]
  (into []
        (mapcat #(identity/add-made-up-people! tx %))
        (partition-all 1000 (people/people amount now))))

(defn- all-communities [tx]
  (map #(communities/find-by-name tx %) (communities/all-names tx)))

(defn- add-comments!
  "Returns how many votes the comments have."
  [tx post-id thread]
  (let [ids (comments/add-made-up-comments! tx post-id thread)
        votes (for [[id {:keys [votes]}] (map vector ids thread)
                    vote votes]
                (assoc vote :comment-id id))]
    (voting/add-made-up-comment-votes! tx votes)
    (count votes)))

(defn- add-post!
  "Adds a post with everything on it. Returns how much that was."
  [tx {:keys [votes comments] :as post}]
  (let [post-id (content/add-made-up-post! tx post)]
    (voting/add-made-up-votes! tx (map #(assoc % :post-id post-id) votes))
    {:posts 1
     :votes (count votes)
     :comments (count comments)
     :comment-votes (add-comments! tx post-id comments)}))

(defn- add-everything! [tx times now]
  (let [people (add-people! tx (* 500 times) now)
        communities (all-communities tx)
        site {:now now
              :total (* 300 times)
              :communities communities
              :deck (posts/deck communities)
              :people people
              :writers (subvec people 0 (quot (count people) 10))}]
    ;; One post at a time, so only one is ever in memory
    (transduce (map #(add-post! tx (posts/made-up-post site %)))
               (completing (partial merge-with +))
               {:people (count people)}
               (range (:total site)))))

(defn add!
  "Adds `times` the usual amount, in one transaction: everything or nothing. Returns
  how much was added, or nil if there is test data already."
  [db times]
  (jdbc/with-transaction+options [tx db]
    (wait-for-lock! tx)
    (when-not (identity/made-up-people? tx)
      (add-everything! tx times (:now (db/query-one tx {:select [[[:now] :now]]}))))))
