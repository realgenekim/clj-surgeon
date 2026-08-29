(ns verify-candidate-edit-projection
  "Fail closed unless the candidate's actual edit schema reaches Codex intact."
  (:require
   [capture-codex-mcp-registry :as registry]
   [cheshire.core :as json]
   [clojure.java.io :as io])
  (:import
   (java.math BigInteger)
   (java.security MessageDigest)))

(def receipt-schema "clj-surgeon.candidate-edit-client-projection.v1")
(def expected-tool "edit_clojure")
(def advertised-tool-names
  ["inspect_clojure" "apply_clojure_changes" "edit_clojure"
   "transform_clojure"])

(defn- parse-pairs [args]
  (when (odd? (count args))
    (throw (ex-info "Expected --key value pairs" {:args args})))
  (into {} (map (fn [[key value]] [(keyword (subs key 2)) value]))
        (partition 2 args)))

(defn- read-json [path]
  (json/parse-string (slurp (io/file path)) true))

(defn- sha256 [value]
  (let [digest (MessageDigest/getInstance "SHA-256")]
    (.update digest (.getBytes (json/generate-string value) "UTF-8"))
    (format "%064x" (BigInteger. 1 (.digest digest)))))

(defn- fail! [message data]
  (throw (ex-info message data)))

(defn verify! [advertised client expected-commit expected-tree]
  (let [advertised-tool (:tool advertised)
        observed-tools (:tool-projection client)
        observed-tool (first observed-tools)
        advertised-input (:inputSchema advertised-tool)
        observed-input (:input-schema observed-tool)
        advertised-within (get-in advertised-input
                                  [:properties :edits :items :properties :within])
        observed-within (get-in observed-input
                                [:properties :edits :items :properties :within])
        advertised-edit-required
        (get-in advertised-input [:properties :edits :items :required])
        observed-edit-required
        (get-in observed-input [:properties :edits :items :required])
        projection-normalization
        (cond
          (= advertised-input observed-input) :none
          (= (dissoc advertised-input :anyOf) observed-input)
          :drop-top-level-any-of
          :else nil)
        expected-source
        (assoc registry/mcp-registry-observation-source
               :server-selector {:field "name" :value "clj-surgeon"})]
    (when-not (and (= "clj-surgeon.advertised-edit-surface.v1"
                      (:schema advertised))
                   (:ok advertised)
                   (= advertised-tool-names (:tool-names advertised))
                   (= expected-tool (:selected-tool-name advertised)))
      (fail! "Advertised receipt is not the exact canonical MCP surface"
             {:advertised-schema (:schema advertised)
              :advertised-ok (:ok advertised)
              :tool-names (:tool-names advertised)
              :selected-tool-name (:selected-tool-name advertised)}))
    (when-not (and (= "clj-surgeon.codex-mcp-registry.v1" (:schema client))
                   (:ok client)
                   (= expected-source (:observation-source client))
                   (= [expected-tool] (:tool-names client))
                   (= 1 (count observed-tools)))
      (fail! "Codex registry is not the exact one-tool MCP projection"
             {:client-schema (:schema client)
              :client-ok (:ok client)
              :observation-source (:observation-source client)
              :tool-names (:tool-names client)
              :tool-count (count observed-tools)}))
    (when-not (= expected-tool (:name advertised-tool) (:name observed-tool))
      (fail! "Tool identity changed across the client boundary"
             {:advertised (:name advertised-tool)
              :observed (:name observed-tool)}))
    (when-not (= advertised-within observed-within)
      (fail! "The optional within schema changed across the client boundary"
             {:advertised advertised-within :observed observed-within}))
    (when (or (some #{"within"} advertised-edit-required)
              (some #{"within"} observed-edit-required))
      (fail! "within is still client-required"
             {:advertised-required advertised-edit-required
              :observed-required observed-edit-required}))
    (when-not projection-normalization
      (fail! "The client changed the advertised input schema"
             {:advertised advertised-input :observed observed-input}))
    {:schema receipt-schema
     :ok true
     :candidate {:commit expected-commit :tree expected-tree}
     :server-advertised-tool-names (:tool-names advertised)
     :client-tool-names (:tool-names client)
     :client-enabled-tool-filter [expected-tool]
     :projection-normalization projection-normalization
     :within-optional true
     :advertised-input-sha256 (sha256 advertised-input)
     :client-input-sha256 (sha256 observed-input)
     :advertised-within-sha256 (sha256 advertised-within)
     :client-within-sha256 (sha256 observed-within)
     :registry-observation-source (:observation-source client)}))

(defn -main [& args]
  (let [{:keys [advertised registry commit tree]} (parse-pairs args)
        result (verify! (read-json advertised) (read-json registry)
                        commit tree)]
    (println (json/generate-string result {:pretty true}))))

(apply -main *command-line-args*)
