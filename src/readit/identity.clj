(ns readit.identity
  "Users and logins. Other modules may use only this namespace."
  (:require [next.jdbc :as jdbc]
            [readit.db :as db]
            [readit.identity.passwords :as passwords]
            [readit.identity.sessions :as sessions]))

(def session-lifetime sessions/lifetime)

(defn sign-up!
  "Returns {:user ... :token ...}, or nil if the username is taken."
  [db {:keys [username password]}]
  (let [password-hash (passwords/hash-password password)]
    (jdbc/with-transaction+options [tx db]
      (when-let [user (db/query-one tx {:insert-into :users
                                        :values [{:username username
                                                  :password-hash password-hash}]
                                        :on-conflict [[:lower :username]]
                                        :do-nothing true
                                        :returning [:id :username]})]
        {:user user :token (sessions/create! tx (:id user))}))))

(defn log-in!
  "Returns {:user ... :token ...}, or nil if the username or password is wrong."
  [db {:keys [username password]}]
  (let [user (db/query-one db {:select [:id :username :password-hash]
                               :from [:users]
                               :where [:= [:lower :username] [:lower username]]})]
    (when (passwords/correct? password (:password-hash user))
      (sessions/delete-expired! db (:id user))
      {:user (select-keys user [:id :username])
       :token (sessions/create! db (:id user))})))

(defn log-out! [db token]
  (sessions/delete! db token))

(defn user-for-token
  "The logged-in user, or nil."
  [db token]
  (when-let [id (sessions/user-id db token)]
    (db/query-one db {:select [:id :username] :from [:users] :where [:= :id id]})))

(defn usernames
  "A map from user id to username, for all `ids` in one query."
  [db ids]
  (if (empty? ids)
    {}
    (into {} (map (juxt :id :username))
          (db/query db {:select [:id :username]
                        :from [:users]
                        :where [:in :id (set ids)]}))))

(defn add-made-up-people!
  "Each has a :username and :created-at. Nobody can log in as them. Skips names that
  somebody already has, and returns the ids of the others, in order."
  [db people]
  (->> (db/query db {:insert-into :users
                     :values (for [person people]
                               (assoc (select-keys person [:username :created-at])
                                      :password-hash passwords/unusable-hash))
                     :on-conflict [[:lower :username]]
                     :do-nothing true
                     :returning [:id]})
       (map :id)
       sort))

(defn made-up-people?
  "Have any been added?"
  [db]
  (some? (db/query-one db {:select [:id]
                           :from [:users]
                           :where [:= :password-hash passwords/unusable-hash]
                           :limit 1})))
