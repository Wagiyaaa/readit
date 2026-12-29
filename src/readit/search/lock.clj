(ns readit.search.lock
  "Keeps index writes and rebuilds apart, with a Postgres advisory lock: a lock on
  a number that we choose, not on a table. Each lock ends with its transaction."
  (:require [readit.db :as db]))

;; Any number will do, if nothing else in this database uses it
(def ^:private number 1100)

(defn try-shared!
  "Many workers can hold the lock this way at once. Returns false if a rebuild
  holds it or is waiting for it."
  [tx]
  (:locked (db/query-one tx {:select [[[:pg_try_advisory_xact_lock_shared number]
                                       :locked]]})))

(defn try-alone!
  "Returns false if anyone else holds the lock."
  [tx]
  (:locked (db/query-one tx {:select [[[:pg_try_advisory_xact_lock number]
                                       :locked]]})))

(defn wait-alone!
  "Waits until nobody else holds the lock."
  [tx]
  (db/query-one tx {:select [[[:pg_advisory_xact_lock number]]]}))
