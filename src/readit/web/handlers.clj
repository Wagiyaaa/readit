(ns readit.web.handlers
  "One function per API endpoint: read the request, call a module, respond."
  (:require [readit.comments :as comments]
            [readit.communities :as communities]
            [readit.content :as content]
            [readit.feed :as feed]
            [readit.identity :as identity]
            [readit.search :as search]
            [readit.threads :as threads]
            [readit.voting :as voting]
            [readit.web.responses :as responses]
            [readit.web.session :as session]))

(defn create-user [{:keys [db secure-cookies?]}]
  (fn [{{:keys [body]} :parameters}]
    (if-let [{:keys [user token]} (identity/sign-up! db body)]
      (session/start (responses/created user) token secure-cookies?)
      (responses/error 409 "username-taken" "That username is taken."))))

(defn log-in [{:keys [db secure-cookies?]}]
  (fn [{{:keys [body]} :parameters}]
    (if-let [{:keys [user token]} (identity/log-in! db body)]
      (session/start (responses/ok user) token secure-cookies?)
      (responses/error 401 "wrong-credentials" "Wrong username or password."))))

(defn log-out [{:keys [db secure-cookies?]}]
  (fn [request]
    (when-let [token (session/token request)]
      (identity/log-out! db token))
    (session/end {:status 204} secure-cookies?)))

(defn get-me [_]
  (fn [{:keys [user]}]
    (responses/ok user)))

(defn create-post [{:keys [db]}]
  (fn [{:keys [user] {:keys [body]} :parameters}]
    (if-let [community (communities/find-by-name db (:community body))]
      (->> {:community-id (:id community)
            :author-id (:id user)
            :title (:title body)
            :body (:body body "")}
           (content/create-post! db)
           (feed/show-post db (:id user))
           responses/created)
      (responses/invalid {"community" ["No such community."]}))))

(defn get-post [{:keys [db]}]
  (fn [{:keys [user] {{:keys [id]} :path} :parameters}]
    (if-let [post (content/get-post db id)]
      (responses/ok (feed/show-post db (:id user) post))
      responses/not-found)))

(defn vote [{:keys [db]}]
  (fn [{:keys [user] {{:keys [id]} :path {:keys [direction]} :body} :parameters}]
    (if-let [score (voting/vote! db {:user-id (:id user)
                                     :post-id id
                                     :direction direction})]
      (responses/ok {:score score :my-vote direction})
      responses/not-found)))

(defn list-comments [{:keys [db]}]
  (fn [{:keys [user] {{:keys [id]} :path :keys [query]} :parameters}]
    (if-let [page (threads/page db (:id user) id (merge {:sort "best" :skip 0} query))]
      (responses/ok page)
      responses/not-found)))

(defn create-comment [{:keys [db]}]
  (fn [{:keys [user] {{:keys [id]} :path :keys [body]} :parameters}]
    (if (content/get-post db id)
      (if-let [comment (comments/create! db {:post-id id
                                             :author-id (:id user)
                                             :parent-id (:parent-id body)
                                             :body (:body body)})]
        (responses/created (threads/show-comment db (:id user) comment))
        (responses/invalid {"parent-id" ["You can't reply to this comment any more."]}))
      responses/not-found)))

(defn delete-comment [{:keys [db]}]
  (fn [{:keys [user] {{:keys [id]} :path} :parameters}]
    (case (comments/delete! db id (:id user))
      :deleted {:status 204}
      :not-allowed responses/not-allowed
      :not-found responses/not-found)))

(defn vote-on-comment [{:keys [db]}]
  (fn [{:keys [user] {{:keys [id]} :path {:keys [direction]} :body} :parameters}]
    (if-let [score (voting/vote-on-comment! db {:user-id (:id user)
                                                :comment-id id
                                                :direction direction})]
      (responses/ok {:score score :my-vote direction})
      responses/not-found)))

(defn list-communities [{:keys [db]}]
  (fn [_]
    (responses/ok {:communities (communities/all-names db)})))

(defn get-feed [{:keys [db]}]
  (fn [{:keys [user] {:keys [query]} :parameters}]
    (if-let [page (feed/page db (:id user) (merge {:sort "hot"} query))]
      (responses/ok page)
      (responses/invalid {"cursor" ["Not a valid cursor for this sort."]}))))

(defn search-posts [{:keys [db elastic]}]
  (fn [{:keys [user] {:keys [query]} :parameters}]
    (if-let [page (search/page db elastic (:id user) (merge {:page 1} query))]
      (responses/ok page)
      responses/search-unavailable)))

(defn handlers
  "`context` has :db, :elastic and :secure-cookies?."
  [context]
  {:create-user (create-user context)
   :log-in (log-in context)
   :log-out (log-out context)
   :get-me (session/needs-login (get-me context))
   :create-post (session/needs-login (create-post context))
   :get-post (get-post context)
   :vote (session/needs-login (vote context))
   :list-comments (list-comments context)
   :create-comment (session/needs-login (create-comment context))
   :delete-comment (session/needs-login (delete-comment context))
   :vote-on-comment (session/needs-login (vote-on-comment context))
   :list-communities (list-communities context)
   :get-feed (get-feed context)
   :search (search-posts context)})
