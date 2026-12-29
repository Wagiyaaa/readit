(ns readit.e2e-server
  "Starts the app for browser tests, twice: a small site with known posts, and a full
  one with what `add-test-data` adds. Each has its own database, search and port."
  (:require [integrant.core :as ig]
            [next.jdbc :as jdbc]
            [readit.db :as db]
            [readit.main :as main]
            [readit.search :as search]
            [readit.test-data :as test-data]
            [readit.test-db :as test-db]))

(def database (test-db/database-name "readit_e2e"))
(def port (some-> (System/getenv "E2E_PORT") parse-long))
(def search-alias database)
(def full-database (test-db/database-name "readit_e2e_full"))
(def full-port (some-> (System/getenv "E2E_FULL_PORT") parse-long))

(defn- add-known-posts! [pool]
  ;; Nobody can log in as this user, because the hash matches no password
  (jdbc/execute-one! pool ["insert into users (username, password_hash)
                            values ('seed_user', 'none')"])
  (jdbc/execute-one! pool ["insert into posts (community_id, author_id, title, body, created_at)
                            select (select id from communities where name = 'baking'), 1,
                                   'Seed post ' || n, 'Text of post ' || n,
                                   now() - (61 - n) * interval '1 hour'
                            from generate_series(1, 60) n"]))

(defn- add-full-site! [pool]
  (test-data/add! (db/with-options pool) 1))

(defn clear-old-data!
  ([] (clear-old-data! database))
  ([database]
   (test-db/create-database! database)
   (test-db/delete-search-indexes!
    (search/connect {:url test-db/elastic-url :alias database}))))

(defn- start-site! [database port add-data!]
  (clear-old-data! database)
  (let [config (-> (main/config)
                   (assoc-in [::main/pool :url] (test-db/url database))
                   (assoc-in [::main/elastic :alias] database)
                   (assoc-in [::main/server :port] port)
                   ;; Lets the browser tests confirm that this server is theirs
                   (assoc-in [::main/app :version] (System/getenv "E2E_RUN_ID")))
        ;; Add the posts before the server starts, so no test runs without them
        database-only (ig/init config [::main/pool])]
    (add-data! (::main/pool database-only))
    (ig/halt! database-only)
    (ig/init config)))

(defn start! [_]
  ;; Playwright waits for the small site only, so that one comes last
  (start-site! full-database full-port add-full-site!)
  (start-site! database port add-known-posts!)
  @(promise))
