(ns readit.test-db
  "A separate, real Postgres database for tests."
  (:require [next.jdbc :as jdbc]
            [readit.db :as db]))

(def server-url
  (or (System/getenv "TEST_DATABASE_SERVER") "jdbc:postgresql://127.0.0.1:5433/"))

(defn url [database]
  (str server-url database "?user=readit&password=readit"))

(defn create-database! [database]
  (let [admin (jdbc/get-datasource (url "readit"))]
    (when-not (jdbc/execute-one! admin ["select 1 from pg_database where datname = ?" database])
      (jdbc/execute-one! admin [(str "create database " database)]))))

(def ^:private pool
  (delay (create-database! "readit_test")
         (doto (db/connect (url "readit_test")) db/migrate!)))

(defn connection []
  (db/with-options @pool))

(defn empty-tables
  "Use as a fixture, so every test starts without users or posts."
  [test]
  (jdbc/execute-one! @pool ["truncate users, sessions, posts restart identity"])
  (test))
