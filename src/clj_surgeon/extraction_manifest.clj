(ns clj-surgeon.extraction-manifest
  "Pure, non-authoritative evidence compiler for reviewing namespace extraction."
  (:require
   [clj-surgeon.analyze :as analyze]
   [clj-surgeon.extract :as extract]
   [clj-surgeon.outline :as outline]
   [clj-surgeon.structural-lens :as structural-lens]
   [clojure.set :as set]))

(def ^:private pending-gates
  [{:gate :review-suggested-closures
    :reason :architecture-remains-caller-owned}
   {:gate :resolve-external-callers
    :reason :semantic-provider-not-supplied}
   {:gate :verify-target-absence
    :reason :pure-compiler-cannot-observe-filesystem}
   {:gate :lint-future-files
    :reason :parse-does-not-prove-lint}
   {:gate :compile-future-files
    :reason :parse-does-not-prove-classpath}
   {:gate :run-affected-tests
    :reason :behavior-remains-unverified}])

(defn- refusal [reason data]
  (merge {:ok false
          :reason reason
          :selection-authority false
          :source-unchanged true}
         data))

(defn- string-vector [values]
  (mapv str (or values [])))

(defn- named-form-counts [forms]
  (frequencies (keep (comp str :name) forms)))

(defn- first-selection-failure [counts requested reviewed]
  (or
    (some (fn [root]
            (case (get counts root 0)
              0 [:missing-root {:root root :match-count 0}]
              1 nil
              [:ambiguous-root {:root root :match-count (get counts root)}]))
          requested)
    (some (fn [owner]
            (case (get counts owner 0)
              0 [:missing-reviewed-form {:owner owner :match-count 0}]
              1 nil
              [:ambiguous-reviewed-form
               {:owner owner :match-count (get counts owner)}]))
          reviewed)
    (when-let [root (first (remove (set reviewed) requested))]
      [:requested-root-not-reviewed {:root root}])))

(defn- closure-evidence [zloc root]
  (let [closure (analyze/extraction-closure zloc root)]
    {:root root
     :suggested-forms (mapv :name (:forms closure))
     :dependency-evidence
     (mapv #(select-keys % [:name :type :line :depends-on]) (:forms closure))
     :estimated-lines (:total-lines closure)
     :ranking-basis :exclusive-private-dependency-closure
     :selection-authority false}))

(defn- moved-evidence [forms reviewed]
  (let [by-name (into {} (map (juxt (comp str :name) identity) forms))]
    (mapv
      (fn [name]
        (let [form (get by-name name)]
          {:owner name
           :type (:type form)
           :line (:line form)
           :end-line (:end-line form)
           :platforms (:platforms form)}))
      reviewed)))

(defn- target-require-evidence [plan]
  {:retained (:target-requires plan)
   :omitted (:omitted-target-requires plan)
   :require-policy (:require-policy plan)
   :proof-level (if (= :minimal (:require-policy plan))
                  :free-symbol-proof
                  :copied-exactly)
   :selection-authority false})

(defn- caller-evidence [plan]
  {:selection-authority false
   :internal
   {:proof-level :syntax-structural
    :callers (->> (:remaining-source-callers plan)
                  (sort-by :owner)
                  vec)}
   :workspace-candidates
   {:proof-level :substring-candidate
    :files (:callers-to-review plan)}
   :quoted-vars
   {:proof-level :syntax-exact
    :locations (:quoted-var-references plan)}})

(defn- plan-refusal [plan]
  (refusal (or (:error-type plan) :invalid-candidate)
           (select-keys plan
                        [:error :error-type :reason :path :entry
                         :unsupported-shape])))

(defn compile-manifest
  "Compile guard-ready extraction evidence from one supplied frozen snapshot.

  The result has no write authority. Closure suggestions, candidate callers,
  and caller-supplied target absence remain explicitly non-authoritative."
  [{:keys [file source requested-roots reviewed-forms to target-ns
           workspace-sources require-policy target-before]
    :or {workspace-sources {} require-policy :minimal}}]
  (try
    (let [requested (string-vector requested-roots)
          reviewed (string-vector reviewed-forms)
          target-state (:state target-before)]
      (cond
        (or (not (string? file)) (not (string? source))
            (empty? requested) (empty? reviewed)
            (not (string? to)) (not (string? target-ns)))
        (refusal :invalid-request {})

        (= file to)
        (refusal :source-target-collision {:file file :to to})

        (not= :absent target-state)
        (refusal :target-not-absent
                 {:target-before target-before
                  :proof-gap :target-absence-observation})

        :else
        (let [ol (outline/outline-source file source)
              forms (:forms ol)
              counts (named-form-counts forms)
              selection-failure
              (first-selection-failure counts requested reviewed)]
          (if selection-failure
            (refusal (first selection-failure) (second selection-failure))
            (let [zloc (analyze/string->zloc source)
                  topology (analyze/topological-sort zloc)
                  reviewed-set (set reviewed)
                  selected-cycles
                  (vec (sort (set/intersection reviewed-set
                                               (set (:cycles topology)))))]
              (if (seq selected-cycles)
                (refusal :form-cycle
                         {:form-cycles selected-cycles
                          :cycle-evidence (:cycles topology)})
                (let [plan
                      (extract/compile-plan
                        {:file file
                         :source source
                         :forms reviewed
                         :to to
                         :target-ns target-ns
                         :workspace-sources workspace-sources
                         :require-policy require-policy})]
                  (if (:error plan)
                    (plan-refusal plan)
                    (let [candidates
                          (extract/compile-candidates
                            {:source source
                             :source-file file
                             :target-file to
                             :form-ranges (:_form-texts plan)
                             :target-source (:_new-file-content plan)
                             :target-ns (:target-ns plan)
                             :target-alias (:target-alias plan)
                             :source-referred-forms
                             (:_source-referred-forms plan)})
                          future-source (:source candidates)
                          future-target (:target candidates)]
                      {:ok true
                       :manifest-version 1
                       :selection-authority false
                       :requested-roots requested
                       :suggested-closures
                       (mapv #(closure-evidence zloc %) requested)
                       :reviewed-moved-forms reviewed
                       :moved-form-evidence (moved-evidence forms reviewed)
                       :destination {:file to :namespace target-ns}
                       :snapshot
                       {:source {:file file
                                 :sha256 (structural-lens/source-hash source)}
                        :workspace-source-hashes
                        (into (sorted-map)
                              (map (fn [[path content]]
                                     [(str path)
                                      (structural-lens/source-hash content)]))
                              workspace-sources)
                        :target-before
                        {:state :absent
                         :sha256 nil
                         :proof-level :supplied-frozen-fact}}
                       :candidate
                       {:future-source future-source
                        :future-target future-target
                        :future-source-sha256
                        (structural-lens/source-hash future-source)
                        :future-target-sha256
                        (structural-lens/source-hash future-target)
                        :validation-level :parse-complete}
                       :source-require-proof
                       {:added (:source-require-added plan)
                        :referred-forms (:source-referred-forms plan)
                        :target-alias (:target-alias plan)
                        :proof-level :syntax-structural}
                       :target-require-proof (target-require-evidence plan)
                       :caller-evidence (caller-evidence plan)
                       :form-cycle-evidence []
                       :proof-gaps
                       [{:gap :semantic-caller-proof
                         :reason :semantic-provider-not-supplied}
                        {:gap :target-absence-observation
                         :reason :caller-supplied-fact-not-observed}]
                       :pending-verification-gates pending-gates})))))))))
    (catch Exception error
      (refusal :invalid-candidate {:error (.getMessage error)}))))
