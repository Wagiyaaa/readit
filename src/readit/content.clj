(ns readit.content
  "Posts. Other modules may use only this namespace."
  (:require [readit.db :as db]))

(def ^:private columns
  [:id :community-id :author-id :title :body :score :created-at :hot-rank])

(defn create-post!
  "`post` has :community-id, :author-id, :title and :body."
  [db post]
  (db/query-one db {:insert-into :posts
                    :values [(select-keys post [:community-id :author-id :title :body])]
                    :returning columns}))

(defn get-post [db id]
  (db/query-one db {:select columns :from [:posts] :where [:= :id id]}))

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
