(ns readit.test-data.texts
  "Everything made-up people can write, by community.

  A community has :topics, :points and :words.
  - A topic becomes a post. It has some :titles and :texts, and :answers that only fit
    this topic.
  - A point is a comment that fits almost any post in the community.
  - {bread} in a text stands for one of the :bread words."
  (:require [clojure.string :as str]
            [readit.test-data.about-askreadit :as about-askreadit]
            [readit.test-data.about-baking :as about-baking]
            [readit.test-data.about-clojure :as about-clojure]
            [readit.test-data.chance :as chance]))

(def ^:private known-communities
  {"askreadit" {:topics about-askreadit/topics
                :points about-askreadit/points
                :words about-askreadit/words}
   "baking" {:topics about-baking/topics
             :points about-baking/points
             :words about-baking/words}
   "clojure" {:topics about-clojure/topics
              :points about-clojure/points
              :words about-clojure/words}})

(def ^:private any-community
  "For communities that we wrote nothing about. {community} is its name."
  {:topics [{:titles ["What got you into {community}?"
                      "How did you find {community}?"]
             :texts ["" "I came for one question, and that was three years ago."]
             :answers ["A friend wouldn't stop talking about it."]}
            {:titles ["New to {community}. Where do I start?"
                      "Beginner's guide to {community}?"]
             :texts ["I've read the older posts, and there's so much that I don't know what matters first."]
             :answers ["Pick one small thing and do it this week."]}
            {:titles ["What do people get wrong about {community}?"
                      "Unpopular opinions about {community}"]
             :texts [""]
             :answers ["That you need to spend a lot of money."]}
            {:titles ["Your {community} plans for this month?"
                      "What are you working on? The {community} edition"]
             :texts ["Big or small, finished or not. I'd love to hear about it."]
             :answers ["Finishing what I said I'd finish last month."]}
            {:titles ["I took a year off from {community}. What did I miss?"
                      "How has {community} changed for you?"]
             :texts ["Life got busy. It's good to be back."]
             :answers ["Welcome back! Less than you'd think."]}]
   :points about-askreadit/points
   :words {}})

(defn about [community-name]
  (get known-communities (str/lower-case community-name)
       (assoc-in any-community [:words :community] [community-name])))

(defn- capital [text]
  (str (str/upper-case (subs text 0 1)) (subs text 1)))

(defn fill-in
  "Replaces each {word} with one of `words`. The same `path` gives the same choices,
  so a title and its text talk about the same bread."
  [text words path]
  (str/replace text #"(^|[.!?]\s+)?\{(\w+)\}"
               (fn [[_ sentence-start kind]]
                 (let [word (chance/pick (words (keyword kind)) [path kind])]
                   (if sentence-start
                     (str sentence-start (capital word))
                     word)))))

(def openers
  "Start an answer to somebody's comment."
  ["This." "Exactly." "I'm not so sure." "Same here." "Good point." "Hm, maybe."
   "I'd never thought of it like that." "Yes and no." "Thanks, that helps."
   "I had the opposite experience." "Came here to say this." "Fair enough."
   "Agreed, with one exception." "That's what I thought, too." "Interesting."
   "Respectfully, no." "Ha!" "You're right."])

(def replies
  "Short answers to somebody's comment, which fit anywhere."
  ["Can you say a bit more about that? I'm curious how it went."
   "I tried this after reading your comment, and it works."
   "How long did it take you?"
   "Saving this for later."
   "This is the answer I was looking for."
   "I've been doing it wrong for years, then. Good to know."
   "Doesn't that get boring after a while?"
   "My brother swears by this. I'll never tell him he was right."
   "That made me laugh out loud on the bus."
   "I'll try it this weekend and report back."
   "It's the \"every day\" part that I can't manage."
   "What would you do differently if you started again?"
   "I think you're both right, and you're talking about different things."
   "Somebody told me the same thing last year, and I should have listened."
   "I wish I'd read this a week ago."
   "It only works if you live alone, trust me."
   "Not everybody has the time for that, though."
   "You've convinced me."
   "I don't agree, but I like how you put it."
   "Did it last? I always go back to my old ways after a month."
   "That's one of those things that's obvious once you've heard it."
   "Who taught you that?"
   "I needed to hear this today. Thank you."
   "It was the other way round for me. Easy at first, then hard."
   "Is that still true, or was it a while ago?"
   "I'd add one thing: don't do it when you're tired."
   "So simple, and I'd never have come up with it."
   "Please tell me you wrote this down somewhere."
   "Wait, is that normal? I thought that was just me."
   "I read this three times, and I'm still smiling."
   "Update: I tried. It went badly. It was my fault, not yours."
   "There's always one person in every group who does this. I'm glad it's you."
   "My experience is about half of that, but I agree with the idea."
   "I'm going to print this and put it on the wall."
   "How did you explain that to the people you live with?"
   "Nope. Tried it, hated it, never again."])

(def closers
  "Sometimes end a comment."
  ["Good luck!" "Let us know how it goes." "But that's just me." "Worth a try, at least."
   "I could be wrong, of course." "It took me far too long to learn that."
   "Your mileage may vary." "Sorry for the long answer." "Hope that helps."
   "I still can't quite believe it." "Ask me again next year." "No regrets so far."])
