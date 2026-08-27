(ns selector-recovery-compact-server
  (:require
   [cheshire.core :as json]
   [clj-surgeon.mcp-http-server :as http-server]
   [clj-surgeon.mcp-inspect :as inspect]
   [clj-surgeon.mcp-inspect-tool :as inspect-tool]
   [clj-surgeon.mcp-operation :as operation]
   [clj-surgeon.mcp-tool :as mcp-tool]
   [selector-recovery-plan :as selector-plan])
  (:import
   (java.util UUID)))

(def plan-ttl-ms (* 10 60 1000))
(defonce retained-plans (atom {}))
(def original-tools-for-profile mcp-tool/tools-for-profile)
(def inspect-runtime-config-var
  (ns-resolve 'clj-surgeon.mcp-inspect-tool 'runtime-config))

(def selector-continuation-schema
  {:type "object"
   :additionalProperties false
   :properties
   {"workspace_root" {:type "string" :minLength 1}
    "selector_plan" {:type "string" :minLength 1}
    "retry"
    {:type "array"
     :minItems 1
     :items
     {:type "object"
      :additionalProperties false
      :properties
      {"requested_owner" {:type "string" :minLength 1}
       "owner" {:type "string" :minLength 1}}
      :required ["requested_owner" "owner"]}}}
   :required ["workspace_root" "selector_plan" "retry"]})

(def compact-inspect-schema
  (-> inspect-tool/inspect-schema
      (update :properties merge (:properties selector-continuation-schema))
      (update :oneOf conj
              {:required ["workspace_root" "selector_plan" "retry"]})))

(defn- normalized
  [value]
  (json/parse-string (json/generate-string value) true))

(defn- plan-id
  []
  (str "selector/" (UUID/randomUUID)))

(defn- now-ms
  []
  (System/currentTimeMillis))

(defn- retain!
  [compiled]
  (let [retained (assoc (:plan compiled) :created-ms (now-ms))]
    (swap! retained-plans assoc (:id retained) retained)
    (:result compiled)))

(defn- unknown-plan-refusal
  [id error-type]
  {:ok false
   :operation "inspect_clojure"
   :error_type error-type
   :error "The selector plan is unknown or expired"
   :plan_id id
   :read_complete false
   :source_unchanged true
   :next_action "repeat_original_request"})

(defn- lookup-plan
  [id]
  (when-let [retained (get @retained-plans id)]
    (if (< (- (now-ms) (:created-ms retained)) plan-ttl-ms)
      retained
      (do
        (swap! retained-plans dissoc id)
        nil))))

(defn- current-hash
  [result file]
  (or (:file_hash result)
      (get (:file_hashes result) file)))

(defn- execute-continuation!
  [config params]
  (let [params (normalized params)
        id (:selector_plan params)]
    (if-let [retained (lookup-plan id)]
      (let [corrected (selector-plan/corrected-request retained params)]
        (if-not (:ok corrected)
          corrected
          (let [result (inspect-tool/execute-inspect! config (:params corrected))
                actual (current-hash result (:file retained))]
            (if (not= (:source-hash retained) actual)
              (selector-plan/stale-source-refusal
                id (:source-hash retained) actual)
              (do
                (when (:ok result)
                  (swap! retained-plans dissoc id))
                result)))))
      (unknown-plan-refusal id "selector-plan-not-found"))))

(defn- execute-initial!
  [config params]
  (let [params (normalized params)
        result (inspect-tool/execute-inspect! config params)]
    (if-let [compiled
             (selector-plan/compile-selector-plan (plan-id) params result)]
      (retain! compiled)
      result)))

(defn execute-compact-inspect!
  [params]
  (if-let [config (some-> inspect-runtime-config-var deref deref)]
    (if (:selector_plan (normalized params))
      (execute-continuation! config params)
      (execute-initial! config params))
    {:ok false
     :operation "inspect_clojure"
     :error_type "server-not-initialized"
     :error "inspect_clojure server is not initialized"
     :read_complete false
     :source_unchanged true
     :next_action "restart_server"}))

(defn compact-summary
  [result]
  (cond
    (:ok result) (inspect/concise-summary result)
    (:plan_id result) (selector-plan/compact-summary result)
    :else (str "inspect_clojure\n  refused · " (:error_type result)
               "\n\n→ " (:next_action result))))

(defn handle-compact-inspect
  [_exchange params callback]
  (operation/invoke!
    {:execute #(execute-compact-inspect! params)
     :summarize compact-summary
     :callback callback}))

(def compact-inspect-tool
  (assoc inspect-tool/inspect-tool
         :schema compact-inspect-schema
         :output-schema {:type "object" :additionalProperties true}
         :tool-fn #'handle-compact-inspect))

(defn compact-tools-for-profile
  [profile]
  (mapv (fn [tool]
          (if (= "inspect_clojure" (:name tool))
            compact-inspect-tool
            tool))
        (original-tools-for-profile profile)))

(defn start
  "Start one isolated benchmark MCP server with the compact selector-plan
  adapter. This namespace is not part of the product runtime."
  [opts]
  (reset! retained-plans {})
  (with-redefs [mcp-tool/tools-for-profile compact-tools-for-profile]
    (http-server/start opts)))
