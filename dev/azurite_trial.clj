(ns azurite-trial
  "Checks that the Azure SDK works against Azurite, our local file storage.
  Run with: clojure -X:azurite-trial"
  (:import (com.azure.core.util BinaryData)
           (com.azure.storage.blob BlobServiceClientBuilder)
           (com.azure.storage.blob.models BlobHttpHeaders)
           (com.azure.storage.blob.sas BlobSasPermission BlobServiceSasSignatureValues)
           (java.net URI)
           (java.net.http HttpClient HttpRequest HttpRequest$BodyPublishers
                          HttpResponse$BodyHandlers)
           (java.time OffsetDateTime)
           (java.util Arrays)))

;; Azurite's published test account, the same on every machine. Not a secret.
(def connection-string
  (str "DefaultEndpointsProtocol=http;"
       "AccountName=devstoreaccount1;"
       "AccountKey=Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==;"
       "BlobEndpoint=http://127.0.0.1:10000/devstoreaccount1;"))

(def http (HttpClient/newHttpClient))

(defn status
  "Sends a request without an account key, as a browser would."
  [request]
  (.statusCode (.send http (.build request) (HttpResponse$BodyHandlers/discarding))))

(defn get-status [url]
  (status (HttpRequest/newBuilder (URI/create url))))

(defn put-status [url bytes]
  (status (-> (HttpRequest/newBuilder (URI/create url))
              (.header "x-ms-blob-type" "BlockBlob")
              (.header "Content-Type" "image/png")
              (.PUT (HttpRequest$BodyPublishers/ofByteArray bytes)))))

(defn signed-url
  "A link that allows one kind of access to one file until `expires`."
  [blob permission expires]
  (str (.getBlobUrl blob) "?"
       (.generateSas blob (BlobServiceSasSignatureValues. expires permission))))

(defn check [label passed?]
  (println (if passed? "PASS" "FAIL") label)
  passed?)

(defn check-storage [_]
  (let [service (-> (BlobServiceClientBuilder.)
                    (.connectionString connection-string)
                    (.buildClient))
        container (.createBlobContainer service (str "trial-" (random-uuid)))
        content (byte-array (map unchecked-byte (range 100000)))
        read-only (.setReadPermission (BlobSasPermission.) true)
        create-only (.setCreatePermission (BlobSasPermission.) true)
        soon (.plusMinutes (OffsetDateTime/now) 5)
        past (.minusMinutes (OffsetDateTime/now) 5)]
    (try
      (let [blob (.getBlobClient container "from-server.png")
            direct (.getBlobClient container "from-browser.png")]
        (.upload blob (BinaryData/fromBytes content))
        (.setHttpHeaders blob (.setContentType (BlobHttpHeaders.) "image/png"))
        (let [results
              [(check "server upload downloads unchanged"
                      (Arrays/equals content (.toBytes (.downloadContent blob))))
               (check "content type is kept"
                      (= "image/png" (.getContentType (.getProperties blob))))
               (check "plain link is refused"
                      (<= 400 (get-status (.getBlobUrl blob)) 499))
               (check "signed link can read"
                      (= 200 (get-status (signed-url blob read-only soon))))
               (check "expired link is refused"
                      (= 403 (get-status (signed-url blob read-only past))))
               (check "read link can't write"
                      (= 403 (put-status (signed-url blob read-only soon) content)))
               (check "signed link can upload directly"
                      (= 201 (put-status (signed-url direct create-only soon) content)))
               (check "direct upload downloads unchanged"
                      (Arrays/equals content (.toBytes (.downloadContent direct))))]]
          (when-not (every? true? results)
            (throw (ex-info "Azurite trial failed" {})))))
      (finally
        (.delete container)))))
