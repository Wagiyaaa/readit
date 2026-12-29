(ns readit.communities
  "Communities. Other modules may use only this namespace."
  (:require [readit.db :as db]))

(defn find-by-name
  "Ignores case. Returns nil if there is no such community."
  [db community-name]
  (db/query-one db {:select [:id :name]
                    :from [:communities]
                    :where [:= [:lower :name] [:lower community-name]]}))

(defn all-names [db]
  (mapv :name (db/query db {:select [:name]
                            :from [:communities]
                            :order-by [[[:lower :name]]]})))

(defn names
  "A map from community id to name, for all `ids` in one query."
  [db ids]
  (if (empty? ids)
    {}
    (into {} (map (juxt :id :name))
          (db/query db {:select [:id :name]
                        :from [:communities]
                        :where [:in :id (set ids)]}))))
