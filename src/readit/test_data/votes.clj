(ns readit.test-data.votes
  "Made-up votes. A vote is {:user-id ... :direction \"up\"}."
  (:require [readit.test-data.chance :as chance]))

(defn votes
  "One vote each from `amount` different people. `liked` is the share that votes up."
  [people amount liked path]
  (map-indexed (fn [n user-id]
                 {:user-id user-id
                  :direction (if (< (chance/number [path :direction n]) liked) "up" "down")})
               (chance/pick-different people amount [path :voter])))

(defn totals [votes]
  (let [counts (frequencies (map :direction votes))]
    {:upvotes (get counts "up" 0)
     :downvotes (get counts "down" 0)}))

(defn score [votes]
  (let [{:keys [upvotes downvotes]} (totals votes)]
    (- upvotes downvotes)))
