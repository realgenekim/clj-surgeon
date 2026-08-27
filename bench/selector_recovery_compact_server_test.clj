(ns selector-recovery-compact-server-test
  (:require
   [clj-surgeon.mcp-inspect-tool :as inspect-tool]
   [clojure.test :refer [deftest is run-tests]]
   [selector-recovery-compact-server :as server]))

(defn retained-plan [source-hash]
  {:id "selector/stale-probe"
   :workspace-root "/tmp/selector-stale-probe"
   :file "src/example.clj"
   :source-hash source-hash
   :request
   {:workspace_root "/tmp/selector-stale-probe"
    :requests
    [{:id "probe"
      :operation "forms"
      :file "src/example.clj"
      :forms ["wrong-owner"]
      :expect {:forms 1}}]
    :expect {:files 1 :requests 1}}
   :missing ["wrong-owner"]
   :available-owner-set #{"right-owner"}
   :created-ms (System/currentTimeMillis)})

(deftest stale-plan-refuses-after-the-corrected-read
  (let [plan (retained-plan "frozen-hash")
        continuation
        {:workspace_root "/tmp/selector-stale-probe"
         :selector_plan "selector/stale-probe"
         :retry [{:requested_owner "wrong-owner"
                  :owner "right-owner"}]}]
    (reset! server/retained-plans {(:id plan) plan})
    (with-redefs [inspect-tool/execute-inspect!
                  (fn [_ _]
                    {:ok true
                     :read_complete true
                     :file_hashes {"src/example.clj" "changed-hash"}})]
      (let [result (#'server/execute-continuation! {} continuation)]
        (is (false? (:ok result)))
        (is (= "selector-plan-source-stale" (:error_type result)))
        (is (= "frozen-hash" (:expected_source_hash result)))
        (is (= "changed-hash" (:actual_source_hash result)))
        (is (:source_unchanged result))
        (is (contains? @server/retained-plans "selector/stale-probe"))))))

(let [{:keys [fail error]} (run-tests)]
  (when (pos? (+ fail error))
    (System/exit 1)))
