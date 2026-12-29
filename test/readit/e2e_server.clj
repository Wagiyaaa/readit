(ns readit.e2e-server
  "Starts the app for browser tests, with its own database and known posts."
  (:require [integrant.core :as ig]
            [next.jdbc :as jdbc]
            [readit.main :as main]
            [readit.search :as search]
            [readit.test-db :as test-db]))

(def database (test-db/database-name "readit_e2e"))
(def port (some-> (System/getenv "E2E_PORT") parse-long))
(def search-alias database)

(defn- add-data! [pool]
  ;; Nobody can log in as this user, because the hash matches no password
  (jdbc/execute-one! pool ["insert into users (username, password_hash)
                            values ('seed_user', 'none')"])
  (jdbc/execute-one! pool ["insert into posts (community_id, author_id, title, body, created_at)
                            select (select id from communities where name = 'baking'), 1,
                                   'Seed post ' || n, 'Text of post ' || n,
                                   now() - (61 - n) * interval '1 hour'
                            from generate_series(1, 60) n"]))

(defn clear-old-data! []
  (test-db/create-database! database)
  (test-db/delete-search-indexes!
   (search/connect {:url test-db/elastic-url :alias search-alias})))

(defn start! [_]
  (clear-old-data!)
  (let [config (-> (main/config)
                   (assoc-in [::main/pool :url] (test-db/url database))
                   (assoc-in [::main/elastic :alias] search-alias)
                   (assoc-in [::main/server :port] port)
                   ;; Lets the browser tests confirm that this server is theirs
                   (assoc-in [::main/app :version] (System/getenv "E2E_RUN_ID")))
        ;; Add the posts before the server starts, so no test runs without them
        database-only (ig/init config [::main/pool])]
    (add-data! (::main/pool database-only))
    (ig/halt! database-only)
    (ig/init config)
    @(promise)))
