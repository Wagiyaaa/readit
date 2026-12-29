(ns readit.test-data.posts
  "Made-up posts, each with its votes and comments."
  (:require [clojure.string :as str]
            [readit.test-data.chance :as chance]
            [readit.test-data.texts :as texts]
            [readit.test-data.threads :as threads]
            [readit.test-data.unusual :as unusual]
            [readit.test-data.votes :as votes])
  (:import (java.time Instant)))

(def ^:private thirty-days (* 30 24 60 60 1000))
(def ^:private half-a-day (* 12 60 60 1000))

(defn deck
  "Every ordinary topic of every community, mixed. Posts take topics from it in turn,
  so a topic only comes back after all the others. Each round uses the next title."
  [communities]
  (chance/shuffled (for [community communities
                         topic (:topics (texts/about (:name community)))]
                     (assoc topic :community (:name community)))
                   :deck))

(defn- topic-for [{:keys [deck total]} n]
  (or (unusual/posts (mod (- total n 1) unusual/round))
      (nth deck (mod n (count deck)))))

(defn- community-for
  "The topic's community or, if that doesn't exist here, the first one."
  [{:keys [communities]} {:keys [community]}]
  (or (first (filter #(= (str/lower-case community) (str/lower-case (:name %)))
                     communities))
      (first communities)))

(defn- age
  "In milliseconds. Post 0 is the oldest, and the posts are spread over 30 days."
  [{:keys [total]} n]
  (long (* thirty-days (- 1 (/ (+ n (chance/number [:age n])) total)))))

(defn- popularity
  "From 0 to 1. Most posts are close to 0, and very new ones haven't been seen yet."
  [n age steepness]
  (* (min 1 (/ age half-a-day))
     (Math/pow (chance/number [:popularity n]) steepness)))

(defn- vote-amount [n age topic]
  (let [a-few (+ 1 (* 6 (chance/number [:a-few n])))]
    (or (:votes topic)
        (long (+ a-few (* 450 (popularity n age 8)))))))

(defn- post-votes [{:keys [people]} n age topic]
  (let [amount (vote-amount n age topic)]
    ;; With enough votes that most of these posts end up below zero
    (if (and (nil? (:votes topic)) (< (chance/number [:disliked n]) 0.04))
      (votes/votes people (+ 8 amount) 0.25 [:post-vote n])
      (votes/votes people amount (+ 0.8 (* 0.19 (chance/number [:liked n])))
                   [:post-vote n]))))

(defn- comment-amount [n age topic]
  (or (:comments topic)
      (long (+ 0.7 (* 44 (popularity n age 5) (+ 0.5 (chance/number [:comments n])))))))

(defn made-up-post
  "Post `n` of `site`, which has:
  - :total, the number of posts, and the :deck of topics
  - the :communities, the ids of the :people, and of the :writers among them
  - :now, because nothing may be dated later

  Returns the post, with its :votes and :comments."
  [{:keys [deck people writers ^Instant now] :as site} n]
  (let [topic (topic-for site n)
        community (community-for site topic)
        {:keys [words points]} (texts/about (:name community))
        age (age site n)
        posted-at (.minusMillis now age)
        round (quot n (count deck))
        in-round (fn [versions] (nth versions (mod round (count versions))))
        votes (post-votes site n age topic)
        comments (threads/thread {:topic topic :points points :words words
                                  :amount (comment-amount n age topic)
                                  :posted-at posted-at :now now
                                  :post-votes (count votes)
                                  :people people :writers writers
                                  :path [:thread n]})]
    {:community-id (:id community)
     :author-id (chance/pick writers [:author n])
     :title (texts/fill-in (in-round (:titles topic)) words [:words n])
     :body (texts/fill-in (in-round (:texts topic)) words [:words n])
     :created-at posted-at
     :score (votes/score votes)
     :comment-count (count comments)
     :votes votes
     :comments comments}))
