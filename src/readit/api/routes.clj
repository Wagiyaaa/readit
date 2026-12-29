(ns readit.api.routes
  "Every request the API accepts, as data."
  (:require [readit.api.schemas :as schemas]))

(def needs-login {:security [{"session" []}]})
(def needs-body {:requestBody {:required true}})

(defn error [description]
  {:description description :body #'schemas/ApiError})

(defn routes
  "`handlers` maps an endpoint name, such as :create-post, to its function."
  [handlers]
  ["/api"
   ["/users"
    {:post {:summary "Sign up and log in"
            :openapi (assoc needs-body :operationId "createUser")
            :parameters {:body #'schemas/NewUser}
            :responses {201 {:description "Signed up. Sets the session cookie."
                             :body #'schemas/User}
                        409 (error "Username taken, ignoring case")
                        422 (error "Invalid username or password")}
            :handler (handlers :create-user)}}]
   ["/session"
    {:post {:summary "Log in"
            :openapi (assoc needs-body :operationId "logIn")
            :parameters {:body #'schemas/Credentials}
            :responses {200 {:description "Logged in. Sets the session cookie."
                             :body #'schemas/User}
                        401 (error "Wrong username or password")
                        422 (error "Missing username or password")}
            :handler (handlers :log-in)}
     :delete {:summary "Log out"
              :description "Also succeeds when nobody is logged in."
              :openapi {:operationId "logOut"}
              :responses {204 {:description "Logged out"}}
              :handler (handlers :log-out)}}]
   ["/me"
    {:get {:summary "The logged-in user"
           :openapi (assoc needs-login :operationId "getMe")
           :responses {200 {:description "The logged-in user"
                            :body #'schemas/User}
                       401 (error "Not logged in")}
           :handler (handlers :get-me)}}]
   ["/posts"
    {:post {:summary "Create a text post"
            :openapi (merge needs-login needs-body {:operationId "createPost"})
            :parameters {:body #'schemas/NewPost}
            :responses {201 {:description "The new post"
                             :body #'schemas/Post}
                        401 (error "Not logged in")
                        422 (error "Invalid post or unknown community")}
            :handler (handlers :create-post)}}]
   ["/posts/:id"
    {:get {:summary "One post"
           :openapi {:operationId "getPost"}
           :parameters {:path #'schemas/PostPath}
           :responses {200 {:description "The post" :body #'schemas/Post}
                       404 (error "No such post")}
           :handler (handlers :get-post)}}]
   ["/posts/:id/vote"
    {:put {:summary "Set your vote on a post"
           :description "Sending the same vote again changes nothing."
           :openapi (merge needs-login needs-body {:operationId "vote"})
           :parameters {:path #'schemas/PostPath
                        :body #'schemas/NewVote}
           :responses {200 {:description "The new score" :body #'schemas/VoteResult}
                       401 (error "Not logged in")
                       404 (error "No such post")
                       422 (error "Invalid direction")}
           :handler (handlers :vote)}}]
   ["/communities"
    {:get {:summary "The names of all communities"
           :openapi {:operationId "listCommunities"}
           :responses {200 {:description "Names in alphabetical order"
                            :body #'schemas/Communities}}
           :handler (handlers :list-communities)}}]
   ["/feed"
    {:get {:summary "One page of posts from every community"
           :openapi {:operationId "getFeed"}
           :parameters {:query #'schemas/FeedQuery}
           :responses {200 {:description "Up to 25 posts"
                            :body #'schemas/FeedPage}
                       422 (error "Invalid sort or cursor")}
           :handler (handlers :get-feed)}}]
   ["/search"
    {:get {:summary "Posts that match some words, the best first"
           :description "Every word must match. Finds at most 100 posts."
           :openapi {:operationId "search"}
           :parameters {:query #'schemas/SearchQuery}
           :responses {200 {:description "Up to 25 posts"
                            :body #'schemas/SearchPage}
                       422 (error "Invalid words or page")
                       503 (error "Search isn't available right now")}
           :handler (handlers :search)}}]])
