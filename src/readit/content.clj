(ns readit.content
  "Posts. Other modules may use only this namespace."
  (:require [next.jdbc :as jdbc]
            [readit.db :as db]
            [readit.outbox :as outbox]))

(def post-saved
  "The outbox topic for posts that were just saved."
  "post-saved")

(def ^:private columns
  [:id :community-id :author-id :title :body :score :comment-count
   :created-at :hot-rank])

(defn create-post!
  "`post` has :community-id, :author-id, :title and :body."
  [db post]
  (jdbc/with-transaction+options [tx db]
    (let [saved (db/query-one tx {:insert-into :posts
                                  :values [(select-keys post [:community-id :author-id
                                                              :title :body])]
                                  :returning columns})]
      (outbox/add! tx post-saved [(:id saved)])
      saved)))

(defn add-made-up-post!
  "Like `create-post!`, but also takes :created-at, :score and :comment-count. The
  last two must match the votes and comments that you add. Returns the id. Call this in
  a transaction."
  [tx post]
  (let [row (select-keys post [:community-id :author-id :title :body
                               :created-at :score :comment-count])
        {:keys [id]} (db/query-one tx {:insert-into :posts :values [row] :returning [:id]})]
    (outbox/add! tx post-saved [id])
    id))

(defn get-post [db id]
  (db/query-one db {:select columns :from [:posts] :where [:= :id id]}))

(defn get-posts
  "The posts with these ids that exist, in no particular order."
  [db ids]
  (if (empty? ids)
    []
    (db/query db {:select columns :from [:posts] :where [:in :id (set ids)]})))

(defn posts-after
  "Up to `limit` posts with an id above `id`, lowest first."
  [db id limit]
  (db/query db {:select columns
                :from [:posts]
                :where [:> :id id]
                :order-by [:id]
                :limit limit}))

(defn change-score!
  "Adds `change` to the post's score and returns the new score."
  [db id change]
  (:score (db/query-one db {:update :posts
                            :set {:score [:+ :score change]}
                            :where [:= :id id]
                            :returning [:score]})))

(defn change-comment-count!
  "Adds `change` to the post's number of comments."
  [db id change]
  (db/query-one db {:update :posts
                    :set {:comment-count [:+ :comment-count change]}
                    :where [:= :id id]}))

(defn- correct!
  "`totals` maps post ids to the right number for `column`; posts not in it should
  have 0. Returns how many posts were wrong."
  [db column totals]
  (let [wrong (for [{:keys [id] :as post} (db/query db {:select [:id column] :from [:posts]})
                    :let [right (get totals id 0)]
                    :when (not= right (get post column))]
                {:id id :right right})]
    (doseq [{:keys [id right]} wrong]
      (db/query-one db {:update :posts :set {column right} :where [:= :id id]}))
    (count wrong)))

(defn correct-scores! [db scores]
  (correct! db :score scores))

(defn correct-comment-counts! [db counts]
  (correct! db :comment-count counts))

(def sort-columns {"hot" :hot-rank, "new" :created-at})

(defn list-posts
  "Up to `limit` posts in order. `after` is the last post already seen, as
  {:value ... :id ...}, or nil to start at the top. See decision 0007."
  [db {:keys [sort after limit]}]
  (let [column (sort-columns sort)]
    (db/query db (cond-> {:select columns
                          :from [:posts]
                          :order-by [[column :desc] [:id :desc]]
                          :limit limit}
                   after (assoc :where [:<
                                        [:composite column :id]
                                        [:composite (:value after) (:id after)]])))))
