(ns readit.web.responses)

(defn ok [body] {:status 200 :body body})
(defn created [body] {:status 201 :body body})

(defn error
  ([status code message]
   {:status status :body {:code code :message message}})
  ([status code message fields]
   (assoc-in (error status code message) [:body :fields] fields)))

(defn invalid [fields]
  (error 422 "invalid" "Some of the details aren't valid." fields))

(def not-logged-in (error 401 "not-logged-in" "Log in first."))
(def not-allowed (error 403 "not-allowed" "You can't do that."))
(def search-unavailable
  (error 503 "search-unavailable" "Search isn't available right now. Try again in a moment."))
(def not-found (error 404 "not-found" "Not found."))
