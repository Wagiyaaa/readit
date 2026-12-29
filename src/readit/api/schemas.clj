(ns readit.api.schemas
  "The shape of the data the API accepts and returns.")

;; What clients send

;; In Java, $ also matches before a final line break; (?!\n) rules that out.
(def NewUser
  [:map
   [:username [:re {:description "3 to 20 letters, digits, _ or -"
                    :error/message "Use 3 to 20 letters, digits, _ or -"}
               #"^[A-Za-z0-9_-]{3,20}$(?!\n)"]]
   [:password [:string {:min 12 :max 128
                        :error/message "Use 12 to 128 characters"}]]])

;; Looser than NewUser on purpose: a badly formed username or password is
;; just a wrong login (401), so login doesn't need to explain the rules.
(def Credentials
  [:map
   [:username [:string {:max 128}]]
   [:password [:string {:max 128}]]])

(def NotBlank
  [:re {:description "Must not be blank" :error/message "Must not be blank"} #"\S"])

(def NewPost
  [:map
   [:community [:string {:min 1 :max 50}]]
   [:title [:and
            [:string {:min 1 :max 300}]
            NotBlank]]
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

(def NewComment
  [:map
   [:body [:and
           [:string {:min 1 :max 10000}]
           NotBlank]]
   [:parent-id {:optional true :description "The comment this one answers"}
    [:int {:min 1}]]])

(def CommentPath
  [:map [:id [:int {:min 1}]]])

(def ThreadQuery
  [:map
   [:sort {:optional true :description "Defaults to best"} [:enum "best" "top" "new"]]
   [:parent {:optional true :description "Only the replies below this comment"}
    [:int {:min 1}]]
   [:skip {:optional true
           :description "How many of the first direct replies to leave out"}
    [:int {:min 0}]]])

;; What the API returns

(def Time
  [:string {:description "UTC time, e.g. 2026-12-29T03:00:00Z"}])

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
   [:comment-count :int]
   [:created-at Time]])

(def Comment
  [:map
   [:id [:int {:min 1}]]
   [:parent-id [:maybe {:description "null at the top level"} [:int {:min 1}]]]
   [:author [:maybe {:description "null if deleted, or if the name can't be loaded"}
             :string]]
   [:body [:maybe {:description "null if deleted"} :string]]
   [:deleted :boolean]
   [:score :int]
   [:my-vote Direction]
   [:created-at Time]
   [:hidden-replies
    [:int {:description "Replies below it that aren't in this answer and aren't below another comment in it"}]]])

(def CommentPage
  [:map
   [:comments [:vector {:description "Each comment directly before its replies"} #'Comment]]
   [:hidden [:int {:description "Comments left after these that aren't below one of them"}]]])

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
           "username-taken" "not-allowed" "not-found" "search-unavailable"
           "server-error"]]
   [:message :string]
   [:fields {:optional true :description "Problems by field name"}
    [:map-of :string [:vector :string]]]])
