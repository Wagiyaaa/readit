(ns readit.api.openapi
  "Generates docs/openapi.json, the API description, from the routes."
  (:require [clojure.java.io :as io]
            [jsonista.core :as json]
            [readit.api.routes :as routes]
            [reitit.coercion.malli :as malli]
            [reitit.openapi :as openapi]
            [reitit.ring :as ring]))

(def spec-path "docs/openapi.json")

(def info
  {:info {:title "Readit API" :version "0.1.0"}
   :components {:securitySchemes
                {"session" {:type "apiKey" :in "cookie" :name "session"}}}})

(defn spec
  "The API description as a map."
  []
  (let [spec-route ["/openapi.json"
                    {:get {:no-doc true
                           :openapi info
                           :handler (openapi/create-openapi-handler)}}]
        ;; Only the route data matters here, so no real handlers are needed.
        handlers (constantly (constantly {:status 501}))
        app (ring/ring-handler
             (ring/router [spec-route (routes/routes handlers)]
                          {:data {:coercion malli/coercion}}))]
    ;; x-id is Reitit's own bookkeeping, not part of the API
    (dissoc (:body (app {:request-method :get :uri "/openapi.json"})) :x-id)))

(defn write!
  "Run with: clojure -X:openapi"
  [_]
  (json/write-value (io/file spec-path)
                    (spec)
                    (json/object-mapper {:pretty true}))
  (println "Wrote" spec-path))
