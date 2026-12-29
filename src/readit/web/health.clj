(ns readit.web.health
  "Tells a deploy whether the app is up, and which version is running.")

(defn handler [version]
  (fn [request]
    (if (= "/health" (:uri request))
      {:status 200 :headers {"Content-Type" "text/plain"} :body version}
      {:status 404 :headers {"Content-Type" "text/plain"} :body "Not found"})))
