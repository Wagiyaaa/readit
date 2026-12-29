(ns readit.api.schemas
  "The shape of the data the API accepts and returns.")

;; What clients send

;; In Java, $ also matches before a final line break; (?!\n) rules that out.
(def NewUser
  [:map
   [:username [:re {:description "3 to 20 letters, digits, _ or -"}
               #"^[A-Za-z0-9_-]{3,20}$(?!\n)"]]
   [:password [:string {:min 12 :max 128}]]])

;; Looser than NewUser on purpose: a badly formed username or password is
;; just a wrong login (401), so login doesn't need to explain the rules.
(def Credentials
  [:map
   [:username [:string {:max 128}]]
   [:password [:string {:max 128}]]])

(def NewPost
  [:map
   [:community [:string {:min 1 :max 50}]]
   [:title [:and
            [:string {:min 1 :max 300}]
            [:re {:description "Must not be blank"} #"\S"]]]
   [:body {:optional true} [:string {:max 40000}]]])

(def Direction [:enum "up" "down" "none"])

(def NewVote
  [:map [:direction Direction]])

(def FeedQuery
  [:map
   [:sort {:optional true :description "Defaults to hot"} [:enum "hot" "new"]]
   [:cursor {:optional true
             :description "The next-cursor of the previous page"}
    [:string {:min 1 :max 200}]]])

(def SearchQuery
  [:map
   [:q [:and
        [:string {:min 1 :max 200}]
        [:re {:description "Must not be blank"} #"\S"]]]
   [:page {:optional true :description "Defaults to 1"} [:int {:min 1 :max 4}]]])

(def PostPath
  [:map [:id [:int {:min 1}]]])

;; What the API returns

(def User
  [:map
   [:id [:int {:min 1}]]
   [:username :string]])

(def Post
  [:map
   [:id [:int {:min 1}]]
   [:title :string]
   [:body :string]
   [:community [:maybe {:description "null if the name can't be loaded"} :string]]
   [:author [:maybe {:description "null if the name can't be loaded"} :string]]
   [:score :int]
   [:my-vote Direction]
   [:created-at [:string {:description "UTC time, e.g. 2026-12-29T03:00:00Z"}]]])

(def VoteResult
  [:map
   [:score :int]
   [:my-vote Direction]])

(def Communities
  [:map [:communities [:vector :string]]])

(def FeedPage
  [:map
   [:posts [:vector #'Post]]
   [:next-cursor [:maybe {:description "null on the last page"} :string]]])

(def SearchPage
  [:map
   [:posts [:vector #'Post]]
   [:next-page [:maybe {:description "null on the last page"} :int]]])

(def ApiError
  [:map
   [:code [:enum "invalid" "not-logged-in" "wrong-credentials"
           "username-taken" "not-found" "search-unavailable" "server-error"]]
   [:message :string]
   [:fields {:optional true :description "Problems by field name"}
    [:map-of :string [:vector :string]]]])
