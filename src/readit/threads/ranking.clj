(ns readit.threads.ranking
  "The order of comments. See decision 0010.")

(def ^:private z 1.2816)

(defn likely-share
  "The low end of the likely share of upvotes (the Wilson score). Few votes tell us
  little, so 5 up and 0 down gives 0.753, not 1."
  [upvotes downvotes]
  (if (zero? upvotes)
    0.0
    (let [n (double (+ upvotes downvotes))
          share (/ upvotes n)
          z2 (* z z)
          spread (* z (Math/sqrt (/ (+ (* share (- 1 share)) (/ z2 (* 4 n))) n)))]
      (/ (- (+ share (/ z2 (* 2 n))) spread)
         (+ 1 (/ z2 n))))))

(defn rank
  "A vector that sorts a comment into its place: the smallest comes first. It ends
  with the id, so no two comments share a place."
  [sort {:keys [id upvotes downvotes]}]
  (let [score (- upvotes downvotes)]
    (case sort
      "best" [(- (likely-share upvotes downvotes)) (- score) id]
      "top" [(- score) id]
      "new" [(- id)])))
