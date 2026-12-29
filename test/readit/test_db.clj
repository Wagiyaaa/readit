(ns readit.test-db
  "A separate, real Postgres database for tests."
  (:require [clojure.java.io :as io]
            [next.jdbc :as jdbc]
            [readit.db :as db]))

(def server-url
  (or (System/getenv "TEST_DATABASE_SERVER") "jdbc:postgresql://127.0.0.1:5433/"))

(defn database-name
  "Each copy of the repo gets its own databases, named after its full path, so
  that agents working side by side don't share data."
  [base]
  (format "%s_%08x" base (hash (.getCanonicalPath (io/file ".")))))

(defn url [database]
  (str server-url database "?user=readit&password=readit"))

(defn create-database!
  "Starts from nothing every time, so an edited migration runs again."
  [database]
  (let [admin (jdbc/get-datasource (url "readit"))]
    (jdbc/execute-one! admin [(str "drop database if exists " database " with (force)")])
    (jdbc/execute-one! admin [(str "create database " database)])))

(def ^:private pool
  (delay (create-database! (database-name "readit_test"))
         (doto (db/connect (url (database-name "readit_test"))) db/migrate!)))

(defn connection []
  (db/with-options @pool))

(defn count-queries
  "How many queries run while calling `f`."
  [f]
  (let [queries (atom 0)
        counting (fn [run] (fn [& args] (swap! queries inc) (apply run args)))]
    (with-redefs [db/query (counting db/query)
                  db/query-one (counting db/query-one)]
      (f))
    @queries))

(defn empty-tables
  "Use as a fixture, so every test starts without users or posts."
  [test]
  (jdbc/execute-one! @pool ["truncate users, sessions, posts, votes restart identity"])
  (test))
