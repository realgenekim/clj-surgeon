(ns clj-surgeon.kondo-output-test
  "A large namespace gives a large clj-kondo analysis. Cut output must never
  reach the parser as invalid JSON or EDN: the limit holds real files, and
  output over the limit is its own refusal."
  (:require
   [babashka.fs :as fs]
   [clj-surgeon.binding-rename :as binding-rename]
   [clj-surgeon.forward-refs :as fwd]
   [clj-surgeon.mcp-process :as process-env]
   [clojure.test :refer [deftest is testing]]))

(def ^:private large-file
  "A 4,594-line namespace. Its analysis is 1.1 MB of JSON."
  "bench/fixtures/edit_portfolio/sessionize-format-extraction/before/src/cfp_scheduler_killer/views.clj")

(defn- kondo-result [out exit truncated?]
  {:admission {:status :admitted} :finished? true :exit exit :out out :err ""
   :out-truncated truncated?})

(defn- error-type [f]
  (try (f) nil
       (catch clojure.lang.ExceptionInfo e (:error-type (ex-data e)))))

(deftest forward-refs-read-a-large-real-file
  (if-not (fs/which "clj-kondo")
    (is true "clj-kondo absent; real-analyzer regression skipped")
    (is (vector? (fwd/detect-forward-refs large-file 'cfp-scheduler-killer.views)))))

(deftest forward-refs-cut-output-is-its-own-refusal
  (is (= :forward-reference-analysis-truncated
         (error-type #(fwd/analysis-from-result (kondo-result "{\"analysis\":{\"var-def" 3 true))))))

(defn- analyze-binding [result]
  (with-redefs [process-env/run-bounded! (fn [_] result)]
    (binding-rename/analyze-source "a.clj" "(ns a.b)")))

(deftest binding-analysis-limit-is-the-shared-limit
  (let [seen (atom nil)]
    (with-redefs [process-env/run-bounded! (fn [opts]
                                             (reset! seen opts)
                                             (kondo-result "{:analysis {}}" 0 false))]
      (binding-rename/analyze-source "a.clj" "(ns a.b)"))
    (is (= process-env/kondo-output-limit (:visible-byte-limit @seen)))))

(deftest binding-analysis-accepts-only-finished-kondo-exits
  (testing "exits 0, 2 and 3 carry a complete analysis"
    (doseq [exit [0 2 3]]
      (is (= {:locals []} (analyze-binding (kondo-result "{:analysis {:locals []}}" exit false))) (str exit))))
  (testing "other exits still refuse"
    (doseq [exit [1 64]]
      (is (= :binding-analysis-failed
             (error-type #(analyze-binding (kondo-result "{:analysis {:locals []}}" exit false))))
          (str exit)))))

(deftest binding-analysis-cut-output-is-its-own-refusal
  (is (= :binding-analysis-truncated
         (error-type #(analyze-binding (kondo-result "{:analysis {:loc" 2 true))))))
