(ns readit.db
  "Connects to Postgres and runs queries written as data."
  (:require [honey.sql :as sql]
            [migratus.core :as migratus]
            [next.jdbc :as jdbc]
            [next.jdbc.connection :as connection]
            [next.jdbc.date-time :as date-time])
  (:import (com.zaxxer.hikari HikariDataSource)))

(date-time/read-as-instant)

(defn migrate!
  "Applies any database changes that haven't run yet."
  [pool]
  (migratus/migrate {:store :database
                     :migration-dir "migrations"
                     :db {:datasource pool}}))

(defn connect
  "Opens a pool of connections. Close it with `disconnect!`."
  [url]
  (connection/->pool HikariDataSource {:jdbcUrl url :maximumPoolSize 10}))

(defn disconnect! [pool]
  (.close ^HikariDataSource pool))

(defn with-options
  "Rows come back as plain maps with keys like :created-at."
  [connectable]
  (jdbc/with-options connectable jdbc/unqualified-snake-kebab-opts))

(defn query [db statement]
  (jdbc/execute! db (sql/format statement)))

(defn query-one [db statement]
  (jdbc/execute-one! db (sql/format statement)))
