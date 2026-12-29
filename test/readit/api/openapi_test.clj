(ns readit.api.openapi-test
  (:require [clojure.java.io :as io]
            [clojure.test :refer [deftest is]]
            [jsonista.core :as json]
            [readit.api.openapi :as openapi]))

(deftest spec-file-is-current
  (is (= (json/read-value (json/write-value-as-string (openapi/spec)))
         (json/read-value (io/file openapi/spec-path)))
      "docs/openapi.json is out of date. Run: clojure -X:openapi"))
