(ns readit.voting
  "Votes. Other modules may use only this namespace. See decision 0009."
  (:require [clojure.set :as set]
            [next.jdbc :as jdbc]
            [readit.content :as content]
            [readit.db :as db]))

(def direction->number {"up" 1, "down" -1, "none" 0})
(def number->direction (set/map-invert direction->number))

(defn- save-vote!
  "Saves the vote and returns how much the score should change. Postgres does both
  in one step, so copies of the same vote can't all see `no vote yet`."
  [db {:keys [user-id post-id direction]}]
  (:change (db/query-one db {:insert-into :votes
                             :values [{:post-id post-id
                                       :user-id user-id
                                       :direction (direction->number direction)}]
                             :on-conflict [:post-id :user-id]
                             :do-update-set {:direction :excluded.direction}
                             :returning [[[:- :new.direction
                                           [:coalesce :old.direction [:inline 0]]]
                                          :change]]})))

(defn vote!
  "Returns the post's new score, or nil if there is no such post."
  [db {:keys [post-id] :as vote}]
  (jdbc/with-transaction+options [tx db]
    (when (content/get-post tx post-id)
      (content/change-score! tx post-id (save-vote! tx vote)))))

(defn votes-by
  "A map from post id to \"up\" or \"down\", for one person's votes on `post-ids`."
  [db user-id post-ids]
  (if (or (nil? user-id) (empty? post-ids))
    {}
    (into {} (map (juxt :post-id (comp number->direction :direction)))
          (db/query db {:select [:post-id :direction]
                        :from [:votes]
                        :where [:and
                                [:= :user-id user-id]
                                [:in :post-id (set post-ids)]]}))))

(defn recount!
  "Corrects any score that doesn't match the votes. Returns how many were wrong."
  [db]
  (jdbc/with-transaction+options [tx db]
    ;; New votes wait until we finish
    (jdbc/execute-one! tx ["lock table votes in share mode"])
    (let [totals (db/query tx {:select [:post-id [[:sum :direction] :total]]
                               :from [:votes]
                               :group-by [:post-id]})]
      (content/correct-scores! tx (into {} (map (juxt :post-id :total)) totals)))))
