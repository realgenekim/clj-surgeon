#!/usr/bin/env bb
(ns skiff-pressure-policy-test
  (:require
   [babashka.fs :as fs]
   [clojure.test :refer [deftest is run-tests testing]])
  (:import
   (java.lang ProcessHandle)))

(load-file "dev/experiments/skiff_pressure_policy.clj")
(require '[skiff-pressure-policy :as policy])

(def provisional-policy
  {:provisional true
   :enter {:swap-used-ratio 0.90
           :normalized-load 1.50
           :runnable-ratio 1.00
           :samples 2}
   :critical {:swap-used-ratio 0.90
              :normalized-load 4.00
              :runnable-ratio 2.00}
   :exit {:normalized-load 0.75
          :runnable-ratio 0.50
          :samples 3}
   :cooldown-ms 120000
   :launch-cooldown-ms 60000
   :max-sample-age-ms 75000
   :mission-lease {:authorities #{:paved-workflow}
                   :max-launches 64
                   :max-duration-ms 1800000}
   :runaway-ms {:heavy-analyzer 120000}})

(defn sample
  [at-ms load1 runnable]
  {:at-ms at-ms
   :load1 load1
   :logical-cpus 8
   :runnable-count runnable
   :swap-used-bytes 34900000000
   :swap-total-bytes 35800000000})

(deftest retained-one-plus-two-plus-two-replay-fails-closed
  (testing "the retained evidence has no exact runnable count, so it cannot claim safe admission"
    (let [first-step (policy/advance-pressure
                       provisional-policy
                       (policy/initial-state)
                       (sample 0 20.7 nil))
          admission (policy/admission-decision
                      provisional-policy first-step :heavy-analyzer)]
      (is (false? (get-in first-step [:observation :metrics-complete?])))
      (is (= :defer (:action admission)))
      (is (= :pressure-metrics-incomplete (:reason admission)))))
  (testing "extreme normalized load plus dangerous swap blocks queued launches without blaming Spotlight"
    (let [steps (reductions
                  #(policy/advance-pressure provisional-policy %1 %2)
                  (policy/initial-state)
                  [(sample 0 20.7 nil)
                   (sample 20000 84.5 nil)
                   (sample 40000 100.5 nil)
                   (sample 60000 118.5 nil)])
          final-step (last steps)
          admission (policy/admission-decision
                      provisional-policy final-step :semantic-provider-launch)]
      (is (= :blocked (:gate final-step)))
      (is (= :critical (:pressure-level final-step)))
      (is (= :defer (:action admission)))
      (is (= :host-pressure (:reason admission)))
      (is (= :multi-factor (:causality admission))))))

(deftest one-minute-sampler-cannot-admit-the-one-plus-two-plus-two-burst
  (let [cached-green (policy/advance-pressure
                       provisional-policy (policy/initial-state)
                       {:at-ms -10000 :load1 2.0 :logical-cpus 8
                        :runnable-count 2
                        :swap-used-bytes 34900000000
                        :swap-total-bytes 35800000000})
        first-decision (policy/admission-decision
                         provisional-policy cached-green :heavy-analyzer 0)
        after-first (policy/record-heavy-launch
                      provisional-policy cached-green :heavy-analyzer 0)
        second-decision (policy/admission-decision
                          provisional-policy after-first :heavy-analyzer 20000)
        fifth-decision (policy/admission-decision
                         provisional-policy after-first
                         :semantic-provider-launch 48000)]
    (is (= :admit (:action first-decision)))
    (is (= :defer (:action second-decision)))
    (is (= :heavy-launch-cooldown (:reason second-decision)))
    (is (= :defer (:action fifth-decision)))
    (is (= 12000 (get-in fifth-decision
                         [:decay :launch-cooldown-remaining-ms])))))

(deftest stale-green-sample-cannot-reopen-heavy-work
  (let [green (policy/advance-pressure
                provisional-policy (policy/initial-state)
                (sample 0 2.0 2))
        decision (policy/admission-decision
                   provisional-policy green :heavy-analyzer 76000)]
    (is (= :defer (:action decision)))
    (is (= :pressure-sample-stale (:reason decision)))))

(defn lease-request
  ([] (lease-request {}))
  ([overrides]
   (merge {:mission-id "full-suite-001"
           :authority :paved-workflow
           :owner-token "runner-17/start-100"
           :cwd "/repo/integration"
           :scope-hash "sha256:fixture-suite"
           :launch-limit 32
           :duration-ms 600000
           :now-ms 0}
          overrides)))

(deftest only-a-paved-workflow-can-mint-a-heavy-work-lease
  (let [accepted (policy/grant-mission-lease
                   provisional-policy (lease-request))
        agent-declared (policy/grant-mission-lease
                         provisional-policy
                         (lease-request {:authority :agent-declared}))
        oversized (policy/grant-mission-lease
                    provisional-policy
                    (lease-request {:launch-limit 65}))]
    (is (:ok accepted))
    (is (= :refuse (:action agent-declared)))
    (is (= :lease-authority-invalid (:reason agent-declared)))
    (is (= :lease-launch-budget-invalid (:reason oversized)))))

(defn fresh-green [at-ms]
  (sample at-ms 2.0 2))

(deftest mission-lease-allows-known-serial-batch-without-hiding-pressure
  (let [lease (:lease (policy/grant-mission-lease
                        provisional-policy (lease-request)))
        start-pressure (policy/advance-pressure
                         provisional-policy (policy/initial-state)
                         (fresh-green 0))
        final
        (loop [index 0
               pressure start-pressure
               lease lease]
          (if (= 32 index)
            {:pressure pressure :lease lease}
            (let [at-ms (* index 1000)
                  request {:mission-id (:mission-id lease)
                           :owner-token (:owner-token lease)
                           :scope-hash (:scope-hash lease)}
                  decision (policy/mission-admission-decision
                             provisional-policy pressure lease request at-ms)
                  _ (is (= :admit (:action decision)))
                  launched (policy/record-mission-launch
                             lease (+ 5000 index) at-ms)
                  exited (policy/record-mission-exit
                           launched (+ 5000 index) (+ at-ms 500))
                  next-pressure (policy/advance-pressure
                                  provisional-policy pressure
                                  (fresh-green (+ at-ms 600)))]
              (recur (inc index) next-pressure exited))))
        exhausted (policy/mission-admission-decision
                    provisional-policy (:pressure final) (:lease final)
                    {:mission-id "full-suite-001"
                     :owner-token "runner-17/start-100"
                     :scope-hash "sha256:fixture-suite"}
                    32000)]
    (is (= 32 (get-in final [:lease :launches-used])))
    (is (= :defer (:action exhausted)))
    (is (= :lease-launch-budget-exhausted (:reason exhausted)))))

(deftest mission-lease-requires-a-post-exit-pressure-sample
  (let [lease (:lease (policy/grant-mission-lease
                        provisional-policy (lease-request)))
        pressure (policy/advance-pressure
                   provisional-policy (policy/initial-state) (fresh-green 0))
        launched (policy/record-mission-launch lease 7001 100)
        exited (policy/record-mission-exit launched 7001 500)
        stale-decision (policy/mission-admission-decision
                         provisional-policy pressure exited
                         {:mission-id "full-suite-001"
                          :owner-token "runner-17/start-100"
                          :scope-hash "sha256:fixture-suite"}
                         600)
        fresh-pressure (policy/advance-pressure
                         provisional-policy pressure (fresh-green 550))
        fresh-decision (policy/mission-admission-decision
                         provisional-policy fresh-pressure exited
                         {:mission-id "full-suite-001"
                          :owner-token "runner-17/start-100"
                          :scope-hash "sha256:fixture-suite"}
                         600)]
    (is (= :post-exit-pressure-sample-required (:reason stale-decision)))
    (is (= :admit (:action fresh-decision)))))

(deftest mission-lease-never-overrides-pressure-scope-or-singleton-laws
  (let [lease (:lease (policy/grant-mission-lease
                        provisional-policy (lease-request)))
        green (policy/advance-pressure
                provisional-policy (policy/initial-state) (fresh-green 0))
        active (policy/record-mission-launch lease 8001 10)
        active-child (policy/mission-admission-decision
                       provisional-policy green active
                       {:mission-id "full-suite-001"
                        :owner-token "runner-17/start-100"
                        :scope-hash "sha256:fixture-suite"}
                       20)
        mismatch (policy/mission-admission-decision
                   provisional-policy green lease
                   {:mission-id "full-suite-001"
                    :owner-token "runner-17/start-100"
                    :scope-hash "sha256:different"}
                   20)
        critical (policy/advance-pressure
                   provisional-policy green (sample 100 84.5 20))
        pressure-stop (policy/mission-admission-decision
                        provisional-policy critical lease
                        {:mission-id "full-suite-001"
                         :owner-token "runner-17/start-100"
                         :scope-hash "sha256:fixture-suite"}
                        100)]
    (is (= :mission-child-active (:reason active-child)))
    (is (= :lease-scope-mismatch (:reason mismatch)))
    (is (= :host-pressure (:reason pressure-stop)))))

(deftest active-mission-blocks-independent-heavy-convoy
  (let [lease (:lease (policy/grant-mission-lease
                        provisional-policy (lease-request)))
        pressure (-> (policy/advance-pressure
                       provisional-policy (policy/initial-state) (fresh-green 0))
                     (policy/activate-mission-lease lease))
        decision (policy/admission-decision
                   provisional-policy pressure :heavy-analyzer 20000)]
    (is (= :defer (:action decision)))
    (is (= :mission-lease-held (:reason decision)))))

(declare start-process)

(deftest fake-paved-mission-runs-serial-children-without-a-minute-per-launch
  (let [lease (:lease (policy/grant-mission-lease
                        provisional-policy
                        (lease-request {:launch-limit 3})))
        pressure (-> (policy/advance-pressure
                       provisional-policy (policy/initial-state) (fresh-green 0))
                     (policy/activate-mission-lease lease))
        final
        (loop [index 0 pressure pressure lease lease pids []]
          (if (= index 3)
            {:pressure pressure :lease lease :pids pids}
            (let [at-ms (* index 100)
                  request {:mission-id (:mission-id lease)
                           :owner-token (:owner-token lease)
                           :scope-hash (:scope-hash lease)}
                  decision (policy/mission-admission-decision
                             provisional-policy pressure lease request at-ms)
                  _ (is (= :admit (:action decision)))
                  child (start-process ["/bin/sleep" "0.02"])
                  active (policy/record-mission-launch lease (.pid child) at-ms)
                  external (policy/admission-decision
                             provisional-policy pressure :heavy-analyzer at-ms)
                  _ (is (= :mission-lease-held (:reason external)))
                  _ (.waitFor child 1000 java.util.concurrent.TimeUnit/MILLISECONDS)
                  exited (policy/record-mission-exit
                           active (.pid child) (+ at-ms 30))
                  next-pressure (policy/advance-pressure
                                  provisional-policy pressure
                                  (fresh-green (+ at-ms 40)))]
              (recur (inc index) next-pressure exited
                     (conj pids (.pid child))))))]
    (is (= 3 (get-in final [:lease :launches-used])))
    (is (= 3 (count (distinct (:pids final)))))
    (is (nil? (get-in final [:lease :active-child-pid])))))

(deftest chronic-swap-alone-does-not-permanently-close-the-gate
  (let [blocked (policy/advance-pressure
                  provisional-policy
                  (policy/initial-state)
                  (sample 0 84.5 20))
        low #(sample % 2.0 2)
        safe-1 (policy/advance-pressure provisional-policy blocked (low 10000))
        safe-2 (policy/advance-pressure provisional-policy safe-1 (low 20000))
        before-cooldown (policy/advance-pressure
                          provisional-policy safe-2 (low 30000))
        after-cooldown (policy/advance-pressure
                         provisional-policy before-cooldown (low 120000))]
    (is (= :blocked (:gate before-cooldown)) "safe samples do not bypass cooldown")
    (is (= :open (:gate after-cooldown))
        "high allocated swap plus low runnable/load recovers after hysteresis")
    (is (= :green (:pressure-level after-cooldown)))))

(deftest a-rebound-resets-decay-hysteresis
  (let [blocked (policy/advance-pressure
                  provisional-policy
                  (policy/initial-state)
                  (sample 0 84.5 20))
        safe-1 (policy/advance-pressure provisional-policy blocked (sample 10000 2.0 2))
        rebound (policy/advance-pressure provisional-policy safe-1 (sample 20000 20.0 12))
        safe-2 (policy/advance-pressure provisional-policy rebound (sample 130000 2.0 2))]
    (is (= 1 (:safe-streak safe-1)))
    (is (= 0 (:safe-streak rebound)))
    (is (= :blocked (:gate safe-2)))
    (is (pos? (get-in safe-2 [:decay :cooldown-remaining-ms])))))

(deftest red-entry-is-conservative-without-chattering
  (let [red-sample (sample 0 12.8 9)
        first-red (policy/advance-pressure
                    provisional-policy (policy/initial-state) red-sample)
        second-red (policy/advance-pressure
                     provisional-policy first-red (assoc red-sample :at-ms 10000))]
    (is (= :open (:gate first-red)) "monitor state requires the configured streak")
    (is (= :defer
           (:action (policy/admission-decision
                      provisional-policy first-red :heavy-analyzer)))
        "a new heavy launch does not exploit entry hysteresis")
    (is (= :blocked (:gate second-red)))))

(deftest lightweight-work-remains-admissible
  (let [blocked (policy/advance-pressure
                  provisional-policy
                  (policy/initial-state)
                  (sample 0 84.5 20))]
    (is (= :admit
           (:action (policy/admission-decision
                      provisional-policy blocked :lightweight-read))))))

(def recovery-pressure
  (policy/advance-pressure provisional-policy
                           (policy/initial-state)
                           (sample 0 84.5 20)))

(deftest recovery-preserves-live-agent-semantic-providers
  (let [process {:pid 101
                 :ppid 10
                 :cwd "/repo/live"
                 :ancestry [{:pid 10 :role :coding-agent :alive true}]
                 :kind :semantic-provider
                 :provider-authority true
                 :ancestry-verified true
                 :parent-agent-alive true
                 :policy-owned false}
        decision (first (policy/recovery-decisions
                          provisional-policy recovery-pressure [process]))]
    (is (= :preserve (:action decision)))
    (is (= :live-agent-provider (:reason decision)))))

(deftest recovery-reaps-only-proven-dead-parent-semantic-providers
  (let [proven {:pid 201 :ppid 1 :cwd "/repo/dead"
                :ancestry [{:pid 20 :role :coding-agent :alive false}]
                :kind :semantic-provider :provider-authority true
                :ancestry-verified true
                :launch-identity-verified true :parent-agent-alive false}
        unproven (assoc proven :pid 202 :provider-authority false)
        ordinary (assoc proven :pid 203 :kind :ordinary-child)
        decisions (policy/recovery-decisions
                    provisional-policy recovery-pressure
                    [proven unproven ordinary])]
    (is (= [:reap :preserve :preserve] (mapv :action decisions)))
    (is (= :dead-parent-provider (:reason (first decisions))))
    (is (= :ownership-unproven (:reason (second decisions))))))

(deftest contradictory-live-ancestry-can-never-be-reaped
  (let [process {:pid 204 :ppid 20 :cwd "/repo/contradiction"
                 :ancestry [{:pid 20 :role :coding-agent :alive true}]
                 :kind :semantic-provider :provider-authority true
                 :ancestry-verified true :launch-identity-verified true
                 :parent-agent-alive false}
        decision (first (policy/recovery-decisions
                          provisional-policy recovery-pressure [process]))]
    (is (= :preserve (:action decision)))
    (is (= :live-agent-provider (:reason decision)))))

(deftest recovery-terminates-only-policy-owned-runaway-analyzers
  (let [owned {:pid 301 :ppid 30 :cwd "/repo/owned"
               :ancestry [{:pid 30 :role :surgeon-gate :alive true}]
               :kind :heavy-analyzer :policy-owned true
               :launch-identity-verified true :admission-owner true
               :runtime-ms 180000}
        young (assoc owned :pid 302 :runtime-ms 1000)
        direct (assoc owned :pid 303 :policy-owned false)
        old-owner (assoc owned :pid 304 :admission-owner false)
        decisions (policy/recovery-decisions
                    provisional-policy recovery-pressure
                    [owned young direct old-owner])]
    (is (= [:terminate :preserve :preserve :preserve] (mapv :action decisions)))
    (is (= :policy-owned-runaway (:reason (first decisions))))
    (is (= :within-runtime-bound (:reason (second decisions))))
    (is (= :unmanaged-analyzer (:reason (nth decisions 2))))
    (is (= :not-current-admission-owner (:reason (nth decisions 3))))))

(deftest runtime-alone-never-authorizes-termination
  (let [green (policy/advance-pressure
                provisional-policy (policy/initial-state) (sample 0 2.0 2))
        process {:pid 305 :ppid 30 :cwd "/repo/owned"
                 :ancestry [{:pid 30 :role :surgeon-gate :alive true}]
                 :kind :heavy-analyzer :policy-owned true
                 :launch-identity-verified true :admission-owner true
                 :runtime-ms 180000}
        decision (first (policy/recovery-decisions
                          provisional-policy green [process]))]
    (is (= :preserve (:action decision)))
    (is (= :host-pressure-not-active (:reason decision)))))

(deftest every-action-has-bounded-forensic-evidence
  (let [process {:pid 401 :ppid 40 :cwd "/repo/evidence"
                 :ancestry [{:pid 40 :role :coding-agent :alive false}]
                 :kind :semantic-provider :provider-authority true
                 :ancestry-verified true
                 :launch-identity-verified true :parent-agent-alive false}
        decision (first (policy/recovery-decisions
                          provisional-policy recovery-pressure [process]))]
    (is (= #{:pid :ppid :cwd :ancestry :action :reason :pressure :decay}
           (set (keys decision))))
    (is (= 401 (:pid decision)))
    (is (= "/repo/evidence" (:cwd decision)))
    (is (vector? (:ancestry decision)))))

(defn start-process [command]
  (.start (ProcessBuilder. ^java.util.List (mapv str command))))

(defn wait-until [timeout-ms f]
  (let [deadline (+ (System/nanoTime) (* timeout-ms 1000000))]
    (loop []
      (cond
        (f) true
        (< (System/nanoTime) deadline) (do (Thread/sleep 10) (recur))
        :else false))))

(defn pid-alive? [pid]
  (let [handle (ProcessHandle/of pid)]
    (and (.isPresent handle) (.isAlive (.get handle)))))

(defn destroy-pid! [pid]
  (when-let [handle (when (.isPresent (ProcessHandle/of pid))
                      (.get (ProcessHandle/of pid)))]
    (.destroyForcibly handle)
    (wait-until 1000 #(not (pid-alive? pid)))))

(defn apply-owned-action! [decision]
  (when (contains? #{:reap :terminate} (:action decision))
    (destroy-pid! (:pid decision))))

(deftest fake-process-boundary-never-kills-the-unowned-or-live
  (let [root (str (fs/create-temp-dir {:prefix "skiff-pressure-policy-"}))
        orphan-pid-file (str root "/orphan.pid")
        python (or (fs/which "python3") (throw (ex-info "python3 missing" {})))
        parent-code (str "import subprocess,sys\n"
                         "p=subprocess.Popen(['/bin/sleep','30'])\n"
                         "open(sys.argv[1],'w').write(str(p.pid))\n")
        parent (start-process [python "-c" parent-code orphan-pid-file])
        _ (.waitFor parent 1000 java.util.concurrent.TimeUnit/MILLISECONDS)
        _ (is (wait-until 1000 #(fs/exists? orphan-pid-file)))
        orphan-pid (parse-long (clojure.string/trim (slurp orphan-pid-file)))
        live-provider (start-process ["/bin/sleep" "30"])
        owned-analyzer (start-process ["/bin/sleep" "30"])
        unmanaged-analyzer (start-process ["/bin/sleep" "30"])
        facts [{:pid orphan-pid :ppid 1 :cwd root
                :ancestry [{:pid (.pid parent) :role :coding-agent :alive false}]
                :kind :semantic-provider :provider-authority true
                :ancestry-verified true
                :launch-identity-verified true :parent-agent-alive false}
               {:pid (.pid live-provider) :ppid (.pid parent) :cwd root
                :ancestry [{:pid (.pid parent) :role :coding-agent :alive true}]
                :kind :semantic-provider :provider-authority true
                :ancestry-verified true
                :launch-identity-verified true :parent-agent-alive true}
               {:pid (.pid owned-analyzer) :ppid (.pid parent) :cwd root
                :ancestry [{:pid (.pid parent) :role :surgeon-gate :alive true}]
                :kind :heavy-analyzer :policy-owned true
                :launch-identity-verified true :admission-owner true
                :runtime-ms 180000}
               {:pid (.pid unmanaged-analyzer) :ppid 1 :cwd root
                :ancestry [] :kind :heavy-analyzer :policy-owned false
                :launch-identity-verified false :runtime-ms 180000}]
        decisions (policy/recovery-decisions
                    provisional-policy recovery-pressure facts)]
    (try
      (doseq [decision decisions] (apply-owned-action! decision))
      (is (not (pid-alive? orphan-pid)))
      (is (pid-alive? (.pid live-provider)))
      (is (not (pid-alive? (.pid owned-analyzer))))
      (is (pid-alive? (.pid unmanaged-analyzer)))
      (finally
        (doseq [pid [orphan-pid (.pid live-provider)
                     (.pid owned-analyzer) (.pid unmanaged-analyzer)]]
          (destroy-pid! pid))
        (fs/delete-tree root)))))

(let [{:keys [fail error]} (run-tests 'skiff-pressure-policy-test)]
  (when (pos? (+ fail error))
    (System/exit 1)))
