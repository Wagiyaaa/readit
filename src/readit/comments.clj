(ns readit.comments
  "Comments. Other modules may use only this namespace. See decision 0010."
  (:require [next.jdbc :as jdbc]
            [readit.content :as content]
            [readit.db :as db]))

(def ^:private columns
  [:id :post-id :parent-id :author-id :body :created-at :upvotes :downvotes])

(defn open?
  "Is there such a comment, and is it not deleted?"
  [db id]
  (some? (:body (db/query-one db {:select [:body] :from [:comments] :where [:= :id id]}))))

(defn- can-reply?
  "`for share` makes a delete of the parent wait until the reply is saved."
  [db post-id parent-id]
  (some? (db/query-one db {:select [:id]
                           :from [:comments]
                           :where [:and
                                   [:= :id parent-id]
                                   [:= :post-id post-id]
                                   [:not= :body nil]]
                           :for [:share]})))

(defn create!
  "`comment` has :post-id, :author-id, :body and, for a reply, :parent-id.
  Returns nil if the parent is unknown, deleted or on another post."
  [db {:keys [post-id parent-id] :as comment}]
  (jdbc/with-transaction+options [tx db]
    (when (or (nil? parent-id) (can-reply? tx post-id parent-id))
      (let [row (select-keys comment [:post-id :parent-id :author-id :body])
            saved (db/query-one tx {:insert-into :comments
                                    :values [row]
                                    :returning columns})]
        (content/change-comment-count! tx post-id 1)
        saved))))

(defn- next-ids!
  "Takes `amount` new ids from Postgres, lowest first."
  [db amount]
  (sort (map :id (db/query db {:select [[[:nextval [:pg_get_serial_sequence "comments" "id"]]
                                         :id]]
                               :from [[[:generate_series 1 amount]]]}))))

(defn add-made-up-comments!
  "Adds a whole thread and returns the ids, in the same order. Each comment has
  :author-id, :body (nil if deleted), :created-at, :upvotes and :downvotes. :parent is
  the place in `thread` of the comment it answers, which must come earlier, or nil.
  The votes and the post's comment count must match what you add. Call this in a
  transaction."
  [tx post-id thread]
  (let [ids (vec (next-ids! tx (count thread)))
        rows (for [[id {:keys [parent] :as comment}] (map vector ids thread)]
               (assoc (select-keys comment [:author-id :body :created-at
                                            :upvotes :downvotes])
                      :id id
                      :post-id post-id
                      :parent-id (when parent (ids parent))))]
    (doseq [batch (partition-all 1000 rows)]
      ;; Postgres only accepts ids we chose if we say so
      (db/query tx {:insert-into [{:overriding-value :system} :comments]
                    :values batch}))
    ids))

(defn delete!
  "Erases the text for good. Returns :deleted, :not-allowed or :not-found.
  Deleting your own comment again is fine."
  [db id user-id]
  (let [{:keys [author-id]} (db/query-one db {:select [:author-id]
                                              :from [:comments]
                                              :where [:= :id id]})]
    (cond
      (nil? author-id) :not-found
      (not= author-id user-id) :not-allowed
      :else (do (db/query-one db {:update :comments
                                  :set {:body nil}
                                  :where [:= :id id]})
                :deleted))))

(defn outline
  "Every comment on a post, without the text: only what is needed to pick some."
  [db post-id]
  (db/query db {:select [:id :parent-id :upvotes :downvotes]
                :from [:comments]
                :where [:= :post-id post-id]}))

(defn by-id
  "A map from id to the whole comment, for all `ids` in one query."
  [db ids]
  (if (empty? ids)
    {}
    (into {} (map (juxt :id identity))
          (db/query db {:select columns :from [:comments] :where [:in :id (set ids)]}))))

(defn change-votes!
  "Adds to the two totals, and returns the new score."
  [db id {:keys [upvotes downvotes]}]
  (:score (db/query-one db {:update :comments
                            :set {:upvotes [:+ :upvotes upvotes]
                                  :downvotes [:+ :downvotes downvotes]}
                            :where [:= :id id]
                            :returning [[[:- :upvotes :downvotes] :score]]})))

(defn correct-votes!
  "`totals` maps comment ids to their right {:upvotes ... :downvotes ...}; comments
  not in it should have none. Returns how many comments were wrong."
  [db totals]
  (let [wrong (for [{:keys [id] :as stored} (db/query db {:select [:id :upvotes :downvotes]
                                                          :from [:comments]})
                    :let [right (get totals id {:upvotes 0 :downvotes 0})]
                    :when (not= right (dissoc stored :id))]
                {:id id :totals right})]
    (doseq [{:keys [id totals]} wrong]
      (db/query-one db {:update :comments :set totals :where [:= :id id]}))
    (count wrong)))

(defn recount!
  "Corrects any post whose number of comments is wrong. Returns how many were."
  [db]
  (jdbc/with-transaction+options [tx db]
    ;; New comments wait until we finish
    (jdbc/execute-one! tx ["lock table comments in share mode"])
    (let [counts (db/query tx {:select [:post-id [[:count :*] :total]]
                               :from [:comments]
                               :group-by [:post-id]})]
      (content/correct-comment-counts! tx (into {} (map (juxt :post-id :total)) counts)))))
