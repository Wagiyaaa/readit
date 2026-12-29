(ns readit.test-data.chance
  "Numbers that look random but are always the same.

  Every choice has a path that names it, such as [:title 12]. The path is turned into
  a number with `hash`. So nothing has to be remembered between choices, and one more
  choice somewhere doesn't change all the others.")

(def ^:private seed "readit")

(defn number
  "From 0 up to, but not including, 1."
  [path]
  (/ (mod (hash [seed path]) 4294967296) 4294967296.0))

(defn whole
  "A whole number from 0 up to, but not including, `end`."
  [end path]
  (long (* end (number path))))

(defn pick [items path]
  (nth items (whole (count items) path)))

(defn shuffled [items path]
  (let [places (map #(number [path %]) (range (count items)))]
    (mapv second (sort-by first (map vector places items)))))

(defn pick-different
  "`amount` different items, or 9 in 10 of them if that is fewer, because drawing the
  last few would take very long."
  [items amount path]
  (->> (range)
       (map #(whole (count items) [path %]))
       distinct
       (take (min amount (quot (* 9 (count items)) 10)))
       (mapv #(nth items %))))
