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

(defn at-once
  "Runs every function at the same moment and returns their results. If one fails, it
  still waits for the others, so that none is running when the next test starts."
  [functions]
  (let [start (promise)
        results (mapv (fn [f] (future @start (f))) functions)]
    (deliver start true)
    (run! #(try (deref %) (catch Exception _)) results)
    (mapv deref results)))

(defn add-users!
  "Faster than signing up, which hashes a password. Returns the new ids."
  [n]
  (map :id (db/query (connection)
                     {:insert-into :users
                      :values (for [_ (range n)]
                                {:username (str (random-uuid)) :password-hash "none"})
                      :returning [:id]})))

(defn add-post!
  "Returns the id of a new post by a new user."
  ([] (add-post! "2026-01-01T12:00:00Z"))
  ([created-at]
   (let [[author] (add-users! 1)]
     (:id (db/query-one (connection)
                        {:insert-into :posts
                         :values [{:community-id 1 :author-id author :title "Post" :body ""
                                   :created-at [:cast created-at :timestamptz]}]
                         :returning [:id]})))))

(defn empty-tables
  "Use as a fixture, so every test starts without users or posts."
  [test]
  (jdbc/execute-one! @pool ["truncate users, sessions, posts, votes, comments,
                              comment_votes restart identity"])
  (test))
