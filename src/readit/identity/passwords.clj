(ns readit.identity.passwords
  (:require [buddy.hashers :as hashers]))

;; Argon2id is slow and uses 19 MiB on purpose, to make guessing expensive.
;; These are OWASP's recommended minimum settings.
(def settings {:alg :argon2id :memory 19456 :iterations 2 :parallelism 1})

(defn hash-password [password]
  (hashers/derive password settings))

(def unknown-user-hash (delay (hash-password "nobody has this password")))

(def unusable-hash
  "For people nobody can log in as. It has the form of a real hash, so checking it
  works and takes the usual time, but no password is known to give all zeros."
  (format "argon2id$%s$%s$%s$%s$%s"
          (apply str (repeat 32 "0"))
          (:memory settings) (:iterations settings) (:parallelism settings)
          (apply str (repeat 64 "0"))))

(defn correct?
  "`password-hash` is nil when the user doesn't exist. We check a password
  anyway, so the response time doesn't reveal which usernames are taken."
  [password password-hash]
  (let [{:keys [valid]} (hashers/verify password
                                        (or password-hash @unknown-user-hash)
                                        {:limit #{:argon2id}})]
    (boolean (and password-hash valid))))
