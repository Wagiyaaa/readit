(ns readit.identity.passwords
  (:require [buddy.hashers :as hashers]))

;; Argon2id is slow and uses 19 MiB on purpose, to make guessing expensive.
;; These are OWASP's recommended minimum settings.
(def settings {:alg :argon2id :memory 19456 :iterations 2 :parallelism 1})

(defn hash-password [password]
  (hashers/derive password settings))

(def unknown-user-hash (delay (hash-password "nobody has this password")))

(defn correct?
  "`password-hash` is nil when the user doesn't exist. We check a password
  anyway, so the response time doesn't reveal which usernames are taken."
  [password password-hash]
  (let [{:keys [valid]} (hashers/verify password
                                        (or password-hash @unknown-user-hash)
                                        {:limit #{:argon2id}})]
    (boolean (and password-hash valid))))
