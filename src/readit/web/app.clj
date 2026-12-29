(ns readit.web.app
  "The whole web app as one function from request to response."
  (:require [muuntaja.core :as muuntaja]
            [readit.api.routes :as routes]
            [readit.web.errors :as errors]
            [readit.web.handlers :as handlers]
            [readit.web.health :as health]
            [readit.web.responses :as responses]
            [readit.web.session :as session]
            [reitit.coercion.malli :as malli]
            [reitit.ring :as ring]
            [reitit.ring.coercion :as coercion]
            [reitit.ring.middleware.muuntaja :as muuntaja-middleware]
            [reitit.ring.middleware.parameters :as parameters]
            [ring.middleware.cookies :as cookies]))

(def json-only
  (muuntaja/create
   (muuntaja/select-formats muuntaja/default-options ["application/json"])))

(defn app
  "`context` has :db, :secure-cookies? and :version."
  [{:keys [db version] :as context}]
  (ring/ring-handler
   (ring/router
    [["/health" {:get {:handler (health/handler version)}}]
     (routes/routes (handlers/handlers context))]
    ;; A request passes through these from top to bottom, then the response
    ;; comes back from bottom to top.
    {:data {:coercion malli/coercion
            :muuntaja json-only
            :middleware [cookies/wrap-cookies
                         parameters/parameters-middleware
                         muuntaja-middleware/format-negotiate-middleware
                         muuntaja-middleware/format-response-middleware
                         errors/middleware
                         muuntaja-middleware/format-request-middleware
                         coercion/coerce-response-middleware
                         coercion/coerce-request-middleware
                         [session/wrap-user db]]}})
   (ring/create-default-handler
    {:not-found (constantly
                 (muuntaja/format-response
                  json-only {} responses/not-found))})))
