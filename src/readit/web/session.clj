(ns readit.web.session
  "Connects the session cookie to the logged-in user."
  (:require [readit.identity :as identity]
            [readit.web.responses :as responses]))

(def cookie-name "session")

(defn token [request]
  (get-in request [:cookies cookie-name :value]))

(defn- cookie [value max-age secure?]
  {:value value
   :max-age max-age
   :path "/"
   :http-only true
   :same-site :lax
   :secure secure?})

(defn start [response token secure?]
  (assoc-in response [:cookies cookie-name]
            (cookie token (.toSeconds identity/session-lifetime) secure?)))

(defn end [response secure?]
  (assoc-in response [:cookies cookie-name] (cookie "" 0 secure?)))

(defn wrap-user
  "Adds the logged-in :user to the request, if there is one."
  [handler db]
  (fn [request]
    (let [token (token request)
          user (when token (identity/user-for-token db token))]
      (handler (cond-> request user (assoc :user user))))))

(defn needs-login [handler]
  (fn [request]
    (if (:user request)
      (handler request)
      responses/not-logged-in)))
