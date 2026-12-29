(ns readit.voting
  "Votes on posts and comments. Other modules may use only this namespace.
  See decisions 0009 and 0010."
  (:require [clojure.set :as set]
            [next.jdbc :as jdbc]
            [readit.comments :as comments]
            [readit.content :as content]
            [readit.db :as db]))

(def direction->number {"up" 1, "down" -1, "none" 0})
(def number->direction (set/map-invert direction->number))

;; Post and comment votes work the same way, in two tables
(def ^:private post-votes {:table :votes :target :post-id})
(def ^:private comment-votes {:table :comment-votes :target :comment-id})

(defn- save-vote!
  "Saves the vote and returns the numbers :before and :after. Postgres does both in
  one step, so copies of the same vote can't all see `no vote yet`."
  [db {:keys [table target]} {:keys [direction] :as vote}]
  (db/query-one db {:insert-into table
                    :values [(assoc (select-keys vote [:user-id target])
                                    :direction (direction->number direction))]
                    :on-conflict [target :user-id]
                    :do-update-set {:direction :excluded.direction}
                    :returning [[[:coalesce :old.direction [:inline 0]] :before]
                                [:new.direction :after]]}))

(defn vote!
  "Returns the post's new score, or nil if there is no such post."
  [db {:keys [post-id] :as vote}]
  (jdbc/with-transaction+options [tx db]
    (when (content/get-post tx post-id)
      (let [{:keys [before after]} (save-vote! tx post-votes vote)]
        (content/change-score! tx post-id (- after before))))))

(defn- change-in
  "How much the number of votes in one direction changes: 1, 0 or -1."
  [direction {:keys [before after]}]
  (- (if (= direction after) 1 0)
     (if (= direction before) 1 0)))

(defn vote-on-comment!
  "Returns the comment's new score, or nil if it is unknown or deleted."
  [db {:keys [comment-id] :as vote}]
  (jdbc/with-transaction+options [tx db]
    (when (comments/open? tx comment-id)
      (let [change (save-vote! tx comment-votes vote)]
        (comments/change-votes! tx comment-id {:upvotes (change-in 1 change)
                                               :downvotes (change-in -1 change)})))))

(defn- add-made-up! [tx {:keys [table target]} votes]
  (doseq [batch (partition-all 1000 votes)]
    (db/query tx {:insert-into table
                  :values (for [{:keys [direction] :as vote} batch]
                            (assoc (select-keys vote [:user-id target])
                                   :direction (direction->number direction)))})))

(defn add-made-up-votes!
  "Adds many votes at once. Each has :post-id, :user-id and :direction. Doesn't change
  any score: the posts must already have the right one."
  [tx votes]
  (add-made-up! tx post-votes votes))

(defn add-made-up-comment-votes!
  "The same as `add-made-up-votes!`, with :comment-id."
  [tx votes]
  (add-made-up! tx comment-votes votes))

(defn- find-votes [db {:keys [table target]} user-id ids]
  (if (or (nil? user-id) (empty? ids))
    {}
    (into {} (map (juxt target (comp number->direction :direction)))
          (db/query db {:select [target :direction]
                        :from [table]
                        :where [:and
                                [:= :user-id user-id]
                                [:in target (set ids)]]}))))

(defn votes-by
  "A map from post id to \"up\" or \"down\", for one person's votes on `post-ids`."
  [db user-id post-ids]
  (find-votes db post-votes user-id post-ids))

(defn comment-votes-by
  "The same as `votes-by`, for comments."
  [db user-id comment-ids]
  (find-votes db comment-votes user-id comment-ids))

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

(defn- count-votes [direction]
  [:filter [:count :*] {:where [:= :direction [:inline direction]]}])

(defn recount-comments!
  "Like `recount!`, for the upvotes and downvotes of comments."
  [db]
  (jdbc/with-transaction+options [tx db]
    (jdbc/execute-one! tx ["lock table comment_votes in share mode"])
    (let [totals (db/query tx {:select [:comment-id
                                        [(count-votes 1) :upvotes]
                                        [(count-votes -1) :downvotes]]
                               :from [:comment-votes]
                               :group-by [:comment-id]})]
      (comments/correct-votes! tx (into {}
                                        (map (juxt :comment-id #(dissoc % :comment-id)))
                                        totals)))))
