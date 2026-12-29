(ns readit.identity.sessions
  "Who is logged in. See decision 0005."
  (:require [readit.db :as db])
  (:import (java.security MessageDigest SecureRandom)
           (java.time Duration Instant)
           (java.util Base64)))

(def lifetime (Duration/ofDays 30))

(def ^:private random (SecureRandom.))

(defn- new-token []
  (let [bytes (byte-array 32)]
    (.nextBytes ^SecureRandom random bytes)
    (.encodeToString (.withoutPadding (Base64/getUrlEncoder)) bytes)))

(defn- hash-token
  "We store only this, so a leaked table can't be used to log in."
  [token]
  (.digest (MessageDigest/getInstance "SHA-256") (.getBytes ^String token "UTF-8")))

(defn create!
  "Returns the token to put in the user's cookie."
  [db user-id]
  (let [token (new-token)]
    (db/query-one db {:insert-into :sessions
                      :values [{:token-hash (hash-token token)
                                :user-id user-id
                                :expires-at (.plus (Instant/now) lifetime)}]})
    token))

(defn user-id [db token]
  (:user-id (db/query-one db {:select [:user-id]
                              :from [:sessions]
                              :where [:and
                                      [:= :token-hash (hash-token token)]
                                      [:> :expires-at (Instant/now)]]})))

(defn delete! [db token]
  (db/query-one db {:delete-from :sessions
                    :where [:= :token-hash (hash-token token)]}))

(defn delete-expired! [db user-id]
  (db/query-one db {:delete-from :sessions
                    :where [:and
                            [:= :user-id user-id]
                            [:<= :expires-at (Instant/now)]]}))
