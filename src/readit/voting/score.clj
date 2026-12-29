(ns readit.voting.score)

(comment
  {:user "ana" :direction :up})

(defn vote-value [vote]
  (if (= (vote :direction) :up)
    1
    -1))

(defn score [votes]
  (->> votes
       (map vote-value)
       (reduce + 0)))