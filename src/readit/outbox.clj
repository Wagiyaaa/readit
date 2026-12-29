(ns readit.outbox
  "Work to do after a change is saved. Other modules may use only this namespace.
  See decision 0002."
  (:require [readit.db :as db]))

(defn add!
  "Call this in the transaction that saves the change, so that both are saved or
  neither is. `topic` says what happened to each of `subject-ids`."
  [db topic subject-ids]
  (when (seq subject-ids)
    (db/query db {:insert-into :outbox
                  :values (for [id subject-ids] {:topic topic :subject-id id})})))

(defn take-due!
  "Up to `limit` rows whose time has come, the longest waiting first. They stay
  ours until the transaction `tx` ends: other workers skip them."
  [tx topic limit]
  (db/query tx {:select [:id :subject-id :tries]
                :from [:outbox]
                :where [:and [:= :topic topic] [:<= :due-at [:now]]]
                :order-by [:due-at :id]
                :limit limit
                :for [:update :skip-locked]}))

(defn finish! [tx row]
  (db/query-one tx {:delete-from :outbox :where [:= :id (:id row)]}))

(defn try-later!
  "Makes the row due again after `wait-ms` milliseconds."
  [tx row wait-ms]
  (db/query-one tx {:update :outbox
                    :set {:tries [:+ :tries 1]
                          ;; now() is when the transaction started, which can be
                          ;; seconds ago
                          :due-at [:+ [:clock_timestamp]
                                   [:* wait-ms [:raw "interval '1 millisecond'"]]]}
                    :where [:= :id (:id row)]}))
