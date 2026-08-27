(ns selector-recovery-plan
  (:require
   [clojure.string :as str]))

(defn- complete-owner-evidence?
  [result]
  (let [owners (:available_owners result)
        returned (or (:available_owners_returned result) (count owners))
        omitted (or (:available_owners_omitted result) 0)
        total (or (:available_owner_count result) returned)]
    (and (seq owners)
         (= (count owners) returned total)
         (zero? omitted)
         (false? (:available_owners_truncated result)))))

(defn- missing-owner-refusal?
  [result]
  (and (= "batch-form-selection-failed" (:error_type result))
       (seq (:selection_failures result))
       (every? #(= "form-not-found" (:failure_kind %))
               (:selection_failures result))
       (complete-owner-evidence? result)))

(defn- source-hash
  [result file]
  (or (:file_hash result)
      (get (:file_hashes result) file)))

(defn compile-selector-plan
  "Compile one complete missing-owner refusal into retained evidence and a
  compact public projection. Return nil when the evidence is incomplete or the
  failure is not mechanically continuable."
  [plan-id request result]
  (when (missing-owner-refusal? result)
    (let [file (get-in result [:failed_request :file])
          hash (source-hash result file)
          owners (vec (:available_owners result))
          missing (mapv :requested_owner (:selection_failures result))
          hypotheses
          (->> (:selection_failures result)
               (mapcat :hypotheses)
               (mapv (juxt :owner :rank)))]
      (when (and (string? plan-id)
                 (not (str/blank? plan-id))
                 (string? file)
                 (string? hash)
                 (seq missing))
        {:plan
         {:id plan-id
          :workspace-root (:workspace_root request)
          :file file
          :source-hash hash
          :request request
          :missing missing
          :available-owners owners
          :available-owner-set (set owners)
          :selection-failures (:selection_failures result)}
         :result
         {:ok false
          :operation "inspect_clojure"
          :error_type "batch-form-selection-failed"
          :read_complete false
          :source_unchanged true
          :failed_stage "selector"
          :plan_id plan-id
          :file file
          :source_hash hash
          :missing missing
          :available_owner_count (count owners)
          :available_owners owners
          :ranking {:authority false
                    :hypotheses hypotheses}
          :next_call
          {:workspace_root (:workspace_root request)
           :selector_plan plan-id
           :retry (mapv (fn [requested]
                          {:requested_owner requested :owner nil})
                        missing)}
          :next_action "choose_exact_owner_and_retry_plan"}}))))

(defn- refusal
  [error-type plan-id message]
  {:ok false
   :operation "inspect_clojure"
   :error_type error-type
   :error message
   :plan_id plan-id
   :read_complete false
   :source_unchanged true
   :next_action "repeat_original_request"})

(defn corrected-request
  "Validate caller selection against one retained plan and reconstruct the
  original request with only missing owners replaced."
  [plan continuation]
  (let [plan-id (:id plan)
        requested-plan (:selector_plan continuation)
        workspace (:workspace_root continuation)
        retry (vec (:retry continuation))
        retry-requested (mapv :requested_owner retry)
        missing (:missing plan)]
    (cond
      (not= plan-id requested-plan)
      (refusal "selector-plan-id-mismatch" plan-id
               "The selector plan id does not match the retained plan")

      (not= (:workspace-root plan) workspace)
      (refusal "selector-plan-workspace-mismatch" plan-id
               "The selector plan belongs to a different workspace")

      (not= (set missing) (set retry-requested))
      (refusal (if (empty? retry)
                 "selector-plan-incomplete"
                 "selector-plan-request-mismatch")
               plan-id
               "The retry must map every and only the missing requested owners")

      (not= (count retry-requested) (count (set retry-requested)))
      (refusal "selector-plan-request-mismatch" plan-id
               "Each missing requested owner must appear exactly once")

      (some #(not (contains? (:available-owner-set plan) (:owner %))) retry)
      (refusal "selector-plan-owner-not-found" plan-id
               "A selected owner is not in the retained frozen vocabulary")

      :else
      (let [replacements (into {} (map (juxt :requested_owner :owner) retry))]
        {:ok true
         :params
         (update (:request plan) :requests
                 (fn [requests]
                   (mapv
                     (fn [request]
                       (update request :forms
                               (fn [forms]
                                 (mapv #(get replacements % %) forms))))
                     requests)))}))))

(defn stale-source-refusal
  [plan-id expected actual]
  {:ok false
   :operation "inspect_clojure"
   :error_type "selector-plan-source-stale"
   :error "The retained selector plan source snapshot is stale"
   :plan_id plan-id
   :expected_source_hash expected
   :actual_source_hash actual
   :read_complete false
   :source_unchanged true
   :next_action "repeat_original_request"})

(defn compact-summary
  [result]
  (if (= "batch-form-selection-failed" (:error_type result))
    (let [hypothesis (ffirst (get-in result [:ranking :hypotheses]))]
      (str "inspect_clojure\n"
           "  refused · selector · " (:file result) "\n"
           "  missing " (str/join ", " (:missing result))
           (when hypothesis
             (str " · I think you may have meant " hypothesis
                  "? (hypothesis only)"))
           "\n  " (:available_owner_count result) " exact owners retained · "
           (:plan_id result)
           "\n\n→ choose one exact listed owner in next_call and retry"))
    (str "inspect_clojure\n  refused · " (:error_type result)
         "\n\n→ " (:next_action result))))
