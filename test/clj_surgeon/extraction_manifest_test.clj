(ns clj-surgeon.extraction-manifest-test
  (:require
   [clj-surgeon.extraction-manifest :as manifest]
   [clojure.test :refer [deftest is testing]]))

(def format-source
  ;; Minimized from the 15-form `format` extraction stratum proposed by the
  ;; sessionize c4299615 planning replay. It retains private helpers, several
  ;; public roots, and three remaining source callers.
  (str
    "(ns sample.format\n"
    "  (:require [clojure.string :as str]))\n\n"
    "(defn- pad-left [x] (str \"<\" x))\n"
    "(defn- pad-right [x] (str x \">\"))\n"
    "(defn- normalize-label [x] (str/upper-case x))\n"
    "(defn- trim-value [x] (str/trim x))\n"
    "(defn format-name [x] (normalize-label (trim-value x)))\n"
    "(defn format-date [x] (pad-left x))\n"
    "(defn format-time [x] (pad-right x))\n"
    "(defn format-count [x] (str x))\n"
    "(defn format-bytes [x] (str x \"B\"))\n"
    "(defn format-rate [x] (str x \"/s\"))\n"
    "(defn format-percent [x] (str x \"%\"))\n"
    "(defn format-owner [x] (format-name x))\n"
    "(defn format-row [x] [(format-date x) (format-time x)])\n"
    "(defn format-card [x] [(format-owner x) (format-row x)])\n"
    "(defn render-table [x] (format-row x))\n"
    "(defn render-card [x] (format-card x))\n"
    "(defn export-owner [x] (format-owner x))\n"))

(def format-request
  {:file "src/sample/format.clj"
   :source format-source
   :requested-roots ["format-card" "format-name"]
   :reviewed-forms ["pad-left" "pad-right" "normalize-label" "trim-value"
                    "format-name" "format-date" "format-time" "format-owner"
                    "format-row" "format-card"]
   :to "src/sample/format/core.clj"
   :target-ns "sample.format.core"
   :require-policy :minimal
   :target-before {:state :absent}
   :workspace-sources
   {"src/sample/report.clj"
    (str "(ns sample.report (:require [sample.format :as fmt]))\n"
         "(defn report [x] (fmt/format-card x))\n")
    "src/sample/pinned.clj"
    (str "(ns sample.pinned (:require [sample.format :as fmt]))\n"
         "(def pinned #'fmt/format-row)\n")
    "src/sample/unrelated.clj"
    "(ns sample.unrelated)\n(defn ok [] :ok)\n"}})

(deftest compiles-a-guard-ready-non-authoritative-manifest
  (let [result (manifest/compile-manifest format-request)]
    (is (:ok result) (pr-str result))
    (is (false? (:selection-authority result)))
    (is (= ["format-card" "format-name"] (:requested-roots result)))
    (is (= (:reviewed-forms format-request) (:reviewed-moved-forms result)))
    (is (= "sample.format.core" (get-in result [:destination :namespace])))
    (is (= :absent (get-in result [:snapshot :target-before :state])))
    (is (= :supplied-frozen-fact
           (get-in result [:snapshot :target-before :proof-level])))

    (testing "each requested root gets bounded dependency-closure evidence"
      (is (= ["format-card" "format-name"]
             (mapv :root (:suggested-closures result))))
      (is (some #{"format-owner"}
                (:reviewed-moved-forms result)))
      (is (some #{"normalize-label"}
                (get-in result [:suggested-closures 1 :suggested-forms])))
      (is (false? (get-in result
                          [:suggested-closures 0 :selection-authority]))))

    (testing "the existing planner contributes internal and target-require proof"
      (is (= ["export-owner" "render-card" "render-table"]
             (mapv :owner
                   (get-in result [:caller-evidence :internal :callers]))))
      (is (= :syntax-structural
             (get-in result [:caller-evidence :internal :proof-level])))
      (is (= ["clojure.string"]
             (get-in result [:target-require-proof :retained])))
      (is (= :free-symbol-proof
             (get-in result [:target-require-proof :proof-level]))))

    (testing "workspace and quoted callers stay evidence, never authority"
      (is (= ["src/sample/pinned.clj" "src/sample/report.clj"]
             (get-in result [:caller-evidence :workspace-candidates :files])))
      (is (= :substring-candidate
             (get-in result
                     [:caller-evidence :workspace-candidates :proof-level])))
      (is (= ["src/sample/pinned.clj"]
             (mapv :file
                   (get-in result [:caller-evidence :quoted-vars :locations]))))
      (is (= :syntax-exact
             (get-in result [:caller-evidence :quoted-vars :proof-level])))
      (is (false? (get-in result [:caller-evidence :selection-authority]))))

    (testing "both future namespaces parse and carry snapshot hashes"
      (is (= 64 (count (get-in result [:snapshot :source :sha256]))))
      (is (= 64 (count (get-in result [:candidate :future-source-sha256]))))
      (is (= 64 (count (get-in result [:candidate :future-target-sha256]))))
      (is (= :parse-complete
             (get-in result [:candidate :validation-level])))
      (is (not= (get-in result [:snapshot :source :sha256])
                (get-in result [:candidate :future-source-sha256]))))

    (testing "known limits remain explicit pending gates"
      (is (= [:review-suggested-closures
              :resolve-external-callers
              :verify-target-absence
              :lint-future-files
              :compile-future-files
              :run-affected-tests]
             (mapv :gate (:pending-verification-gates result))))
      (is (= #{:semantic-caller-proof :target-absence-observation}
             (set (map :gap (:proof-gaps result))))))))

(deftest refuses-invalid-selections-and-candidates
  (doseq [[label request reason]
          [[:missing-root
            (assoc format-request :requested-roots ["format-missing"])
            :missing-root]
           [:ambiguous-root
            (assoc format-request
                   :source (str format-source
                                "(defn format-card [x] [:duplicate x])\n"))
            :ambiguous-root]
           [:reviewed-root-omitted
            (update format-request :reviewed-forms
                    #(vec (remove #{"format-card"} %)))
            :requested-root-not-reviewed]
           [:target-collides-with-source
            (assoc format-request :to "src/sample/format.clj")
            :source-target-collision]
           [:target-not-absent
            (assoc format-request
                   :target-before {:state :present :sha256 "existing"})
            :target-not-absent]
           [:cycle
            {:file "src/sample/cycle.clj"
             :source (str "(ns sample.cycle)\n"
                          "(defn a [] (b))\n"
                          "(defn b [] (a))\n")
             :requested-roots ["a"]
             :reviewed-forms ["a" "b"]
             :to "src/sample/cycle/out.clj"
             :target-ns "sample.cycle.out"
             :target-before {:state :absent}}
            :form-cycle]]]
    (testing (name label)
      (let [result (manifest/compile-manifest request)]
        (is (false? (:ok result)) (pr-str result))
        (is (= reason (:reason result)))
        (is (false? (:selection-authority result)))
        (is (:source-unchanged result))))))
