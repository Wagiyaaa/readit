(ns readit.test-data.threads
  "Made-up comments on one post.

  A comment names its parent by its place in the thread, because ids don't exist yet.
  Parents always come first."
  (:require [clojure.string :as str]
            [readit.test-data.chance :as chance]
            [readit.test-data.texts :as texts]
            [readit.test-data.votes :as votes])
  (:import (java.time Instant)))

(def ^:private three-days (* 3 24 60 60 1000))

(defn- parent
  "The place of the comment that comment `n` answers, or nil at the top level.
  `story` and `answers` are how many comments of each kind the thread starts with."
  [n {:keys [story answers path]}]
  (cond
    (zero? n) nil
    (< n story) (dec n)
    (< n (+ story answers)) nil
    (< (chance/number [path :top-level n]) 0.35) nil
    ;; The square root makes people answer newer comments more often
    :else (+ story (long (* (- n story)
                            (Math/sqrt (chance/number [path :parent n])))))))

(defn- in-turn
  "Goes through the items in a mixed order and starts again at the end, so the same
  text doesn't come back soon."
  [items path n]
  (nth items (mod (+ n (chance/whole (count items) path)) (count items))))

(defn- opinion
  "Usually one sentence or two, sometimes a few paragraphs."
  [{:keys [points path]} n]
  (let [point #(in-turn points [path :points] (+ n (* 7 %)))
        paragraphs (if (< (chance/number [path :long n]) 0.08) 3 1)]
    (str (str/join "\n\n" (map point (range paragraphs)))
         (when (< (chance/number [path :closer n]) 0.2)
           (str " " (chance/pick texts/closers [path :closers n]))))))

(defn- answer [{:keys [path] :as thread} n]
  (let [kind (chance/number [path :kind n])
        reply (in-turn texts/replies [path :replies] n)
        opener (in-turn texts/openers [path :openers] n)]
    (cond
      (< kind 0.45) reply
      (< kind 0.6) (str opener " " reply)
      (< kind 0.65) opener
      :else (str opener " " (opinion thread n)))))

(defn- text
  "`topic` starts with its story, if it has one, and then its answers."
  [n parent {:keys [topic words path] :as thread}]
  (let [prepared (into (vec (:story topic)) (:answers topic))]
    (cond
      (< n (count prepared)) (texts/fill-in (prepared n) words [path :answer n])
      parent (answer thread n)
      :else (opinion thread n))))

(defn- time-of
  "Most comments come soon after the post, and all within three days. Later comments
  have later times, so an answer is never older than its parent."
  [n {:keys [amount path ^Instant posted-at ^Instant now]}]
  (let [open-for (min three-days (- (.toEpochMilli now) (.toEpochMilli posted-at)))
        share (/ (+ n (chance/number [path :time n])) amount)]
    (.plusMillis posted-at (long (* open-for share share)))))

(defn- comment-votes [n {:keys [people post-votes path]}]
  (let [a-few (* 3 (chance/number [path :a-few n]))
        most (+ 4 (* 0.25 post-votes))
        amount (long (+ a-few (* most (Math/pow (chance/number [path :votes n]) 6))))
        liked (if (< (chance/number [path :disliked n]) 0.1)
                0.25
                (+ 0.6 (* 0.4 (chance/number [path :liked n]))))]
    (votes/votes people amount liked [path :vote n])))

(defn- deleted? [n {:keys [topic path]}]
  (and (<= (count (:story topic)) n)
       (< (chance/number [path :deleted n]) 0.03)))

(defn- made-up-comment [n {:keys [writers path] :as thread}]
  (let [parent (parent n thread)
        votes (comment-votes n thread)]
    (merge {:parent parent
            :author-id (chance/pick writers [path :author n])
            :body (when-not (deleted? n thread) (text n parent thread))
            :created-at (time-of n thread)
            :votes votes}
           (votes/totals votes))))

(defn thread
  "`options` has the :topic, the community's :points and :words, the :amount of
  comments, when the post was :posted-at, its number of :post-votes, the :people,
  the :writers among them, :now and a :path for `chance`."
  [{:keys [topic amount] :as options}]
  (let [options (assoc options
                       :points (or (:points topic) (:points options))
                       :story (count (:story topic))
                       :answers (count (:answers topic)))]
    (mapv #(made-up-comment % options) (range amount))))
