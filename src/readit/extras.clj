(ns readit.extras
  "Loads things a page can do without."
  (:require [clojure.tools.logging :as log]))

(defn load-extras
  "Calls `load`. If that fails, logs it and returns {}: posts and comments are still
  worth showing without names or votes. See decision 0008."
  [what load]
  (try
    (load)
    (catch Exception e
      (log/error e "Showing a page without" what)
      {})))
