(ns selector-recovery-plan-test
  (:require
   [clojure.test :refer [deftest is run-tests testing]]
   [selector-recovery-plan :as plan]))

(def file "src/demo.clj")
(def source-hash (apply str (repeat 64 "a")))
(def owners ["alpha" "answer" "beta" "gamma"])

(def request
  {:workspace_root "/tmp/frozen-workspace"
   :requests [{:id "miss"
               :operation "forms"
               :file file
               :forms ["answr"]
               :expect {:forms 1}}]
   :expect {:requests 1 :files 1}})

(def refusal
  {:ok false
   :operation "inspect_clojure"
   :error_type "batch-form-selection-failed"
   :read_complete false
   :source_unchanged true
   :failed_request {:id "miss" :operation "forms" :file file
                    :requested_forms ["answr"]}
   :failures [{:form "answr" :error_type "form-not-found" :match_count 0}]
   :available_owner_count 4
   :available_owners owners
   :available_owners_returned 4
   :available_owners_omitted 0
   :available_owners_truncated false
   :selection_failures
   [{:requested_owner "answr"
     :failure_kind "form-not-found"
     :hypotheses [{:owner "answer"
                   :rank 1
                   :ranking_basis "normalized-levenshtein"
                   :authority false}]}]
   :file_hash source-hash})

(deftest compacts-only-complete-missing-owner-evidence
  (let [{:keys [plan result]}
        (plan/compile-selector-plan "selector/test-plan" request refusal)]
    (is (= "selector/test-plan" (:plan_id result)))
    (is (= source-hash (:source_hash result)))
    (is (= ["answr"] (:missing result)))
    (is (= owners (:available_owners result)))
    (is (false? (get-in result [:ranking :authority])))
    (is (= [["answer" 1]] (get-in result [:ranking :hypotheses])))
    (is (= request (:request plan)))
    (is (= (set owners) (:available-owner-set plan)))
    (testing "truncated evidence remains verbose"
      (is (nil? (plan/compile-selector-plan
                  "selector/truncated" request
                  (assoc refusal :available_owners_truncated true)))))))

(deftest reconstructs-the-original-batch-from-caller-selection
  (let [{retained :plan}
        (plan/compile-selector-plan "selector/test-plan" request refusal)
        corrected
        (plan/corrected-request
          retained
          {:workspace_root "/tmp/frozen-workspace"
           :selector_plan "selector/test-plan"
           :retry [{:requested_owner "answr" :owner "answer"}]})]
    (is (:ok corrected))
    (is (= ["answer"]
           (get-in corrected [:params :requests 0 :forms])))
    (is (= (:expect request) (get-in corrected [:params :expect])))
    (is (nil? (get-in corrected [:params :selector_plan])))))

(deftest invalid-continuations-fail-closed
  (let [{retained :plan}
        (plan/compile-selector-plan "selector/test-plan" request refusal)]
    (doseq [[label continuation error-type]
            [[:wrong-workspace
              {:workspace_root "/tmp/other"
               :selector_plan "selector/test-plan"
               :retry [{:requested_owner "answr" :owner "answer"}]}
              "selector-plan-workspace-mismatch"]
             [:unknown-owner
              {:workspace_root "/tmp/frozen-workspace"
               :selector_plan "selector/test-plan"
               :retry [{:requested_owner "answr" :owner "invented"}]}
              "selector-plan-owner-not-found"]
             [:wrong-missing-owner
              {:workspace_root "/tmp/frozen-workspace"
               :selector_plan "selector/test-plan"
               :retry [{:requested_owner "other" :owner "answer"}]}
              "selector-plan-request-mismatch"]
             [:missing-mapping
              {:workspace_root "/tmp/frozen-workspace"
               :selector_plan "selector/test-plan"
               :retry []}
              "selector-plan-incomplete"]]]
      (testing (name label)
        (let [result (plan/corrected-request retained continuation)]
          (is (false? (:ok result)))
          (is (= error-type (:error_type result)))
          (is (:source_unchanged result))
          (is (false? (:read_complete result))))))))

(deftest stale-source-refusal-names-both-hashes
  (let [actual (apply str (repeat 64 "b"))
        result (plan/stale-source-refusal
                 "selector/test-plan" source-hash actual)]
    (is (= "selector-plan-source-stale" (:error_type result)))
    (is (= source-hash (:expected_source_hash result)))
    (is (= actual (:actual_source_hash result)))
    (is (:source_unchanged result))
    (is (false? (:read_complete result)))
    (is (= "repeat_original_request" (:next_action result)))))

(let [{:keys [fail error]} (run-tests)]
  (when (pos? (+ fail error))
    (System/exit 1)))
