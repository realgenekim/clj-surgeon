(ns skiff-pressure-policy)

(def heavy-launch-kinds
  #{:heavy-analyzer :semantic-provider-launch})

(defn- safe-ratio [numerator denominator]
  (when (and (number? numerator) (number? denominator) (pos? denominator))
    (/ (double numerator) (double denominator))))

(defn initial-state []
  {:gate :open
   :pressure-level :unknown
   :red-streak 0
   :safe-streak 0
   :blocked-at-ms nil
   :cooldown-until-ms 0
   :launch-cooldown-until-ms 0
   :observation {:metrics-complete? false :raw-band :unknown}
   :decay {:safe-streak 0 :cooldown-remaining-ms 0}})

(defn observe-pressure
  [policy {:keys [at-ms load1 logical-cpus runnable-count
                  swap-used-bytes swap-total-bytes]}]
  (let [normalized-load (safe-ratio load1 logical-cpus)
        runnable-ratio (safe-ratio runnable-count logical-cpus)
        swap-used-ratio (safe-ratio swap-used-bytes swap-total-bytes)
        metrics-complete? (every? number?
                                  [normalized-load runnable-ratio swap-used-ratio])
        swap-high? (and (number? swap-used-ratio)
                        (>= swap-used-ratio
                            (get-in policy [:enter :swap-used-ratio])))
        critical? (and swap-high?
                       (or (and (number? normalized-load)
                                (>= normalized-load
                                    (get-in policy [:critical :normalized-load])))
                           (and (number? runnable-ratio)
                                (>= runnable-ratio
                                    (get-in policy [:critical :runnable-ratio])))))
        red? (and metrics-complete?
                  swap-high?
                  (>= normalized-load (get-in policy [:enter :normalized-load]))
                  (>= runnable-ratio (get-in policy [:enter :runnable-ratio])))
        green? (and metrics-complete?
                    (< normalized-load (get-in policy [:exit :normalized-load]))
                    (< runnable-ratio (get-in policy [:exit :runnable-ratio])))
        elevated? (or swap-high?
                      (and (number? normalized-load)
                           (>= normalized-load
                               (get-in policy [:enter :normalized-load])))
                      (and (number? runnable-ratio)
                           (>= runnable-ratio
                               (get-in policy [:enter :runnable-ratio]))))
        raw-band (cond critical? :critical
                       red? :red
                       green? :green
                       elevated? :elevated
                       metrics-complete? :green
                       :else :unknown)]
    {:at-ms at-ms
     :load1 load1
     :logical-cpus logical-cpus
     :runnable-count runnable-count
     :swap-used-ratio swap-used-ratio
     :normalized-load normalized-load
     :runnable-ratio runnable-ratio
     :metrics-complete? metrics-complete?
     :raw-band raw-band
     :causality :multi-factor}))

(defn- with-decay [state at-ms]
  (assoc state :decay
         {:safe-streak (:safe-streak state)
          :cooldown-remaining-ms
          (max 0 (- (or (:cooldown-until-ms state) 0) at-ms))
          :launch-cooldown-remaining-ms
          (max 0 (- (or (:launch-cooldown-until-ms state) 0) at-ms))}))

(defn advance-pressure
  [policy state sample]
  (let [observation (observe-pressure policy sample)
        at-ms (:at-ms observation)
        raw-band (:raw-band observation)
        blocked? (= :blocked (:gate state))
        cooldown-ms (:cooldown-ms policy)
        next-state
        (case raw-band
          :critical
          (assoc state
                 :gate :blocked
                 :pressure-level :critical
                 :red-streak (inc (:red-streak state))
                 :safe-streak 0
                 :blocked-at-ms (or (:blocked-at-ms state) at-ms)
                 :cooldown-until-ms (+ at-ms cooldown-ms))

          :red
          (let [red-streak (inc (:red-streak state))
                enter? (or blocked?
                           (>= red-streak (get-in policy [:enter :samples])))]
            (assoc state
                   :gate (if enter? :blocked :open)
                   :pressure-level :red
                   :red-streak red-streak
                   :safe-streak 0
                   :blocked-at-ms (if enter?
                                    (or (:blocked-at-ms state) at-ms)
                                    (:blocked-at-ms state))
                   :cooldown-until-ms (if enter?
                                        (+ at-ms cooldown-ms)
                                        (:cooldown-until-ms state))))

          :green
          (if blocked?
            (let [safe-streak (inc (:safe-streak state))
                  cooldown-ended? (>= at-ms (:cooldown-until-ms state))
                  enough-safe? (>= safe-streak (get-in policy [:exit :samples]))
                  open? (and cooldown-ended? enough-safe?)]
              (assoc state
                     :gate (if open? :open :blocked)
                     :pressure-level :green
                     :red-streak (if open? 0 (:red-streak state))
                     :safe-streak safe-streak
                     :blocked-at-ms (when-not open? (:blocked-at-ms state))))
            (assoc state
                   :gate :open
                   :pressure-level :green
                   :red-streak 0
                   :safe-streak (inc (:safe-streak state))))

          ;; Unknown and elevated samples cannot establish recovery.
          (assoc state
                 :pressure-level raw-band
                 :safe-streak 0))]
    (-> next-state
        (assoc :observation observation)
        (with-decay at-ms))))

(defn admission-decision
  ([policy state launch-kind]
   (admission-decision policy state launch-kind
                       (get-in state [:observation :at-ms] 0)))
  ([_policy state launch-kind at-ms]
   (let [heavy? (contains? heavy-launch-kinds launch-kind)
         observation (:observation state)
         blocked? (= :blocked (:gate state))
         mission-held? (some? (:active-mission state))
         launch-cooling? (< at-ms (:launch-cooldown-until-ms state 0))
         sample-age-ms (- at-ms (:at-ms observation at-ms))
         stale-sample? (> sample-age-ms (:max-sample-age-ms _policy))
         raw-band (:raw-band observation)
         reason (cond
                  (not heavy?) :lightweight
                  blocked? :host-pressure
                  mission-held? :mission-lease-held
                  launch-cooling? :heavy-launch-cooldown
                  stale-sample? :pressure-sample-stale
                  (not (:metrics-complete? observation)) :pressure-metrics-incomplete
                  (contains? #{:critical :red :elevated} raw-band) :host-pressure
                  :else :pressure-safe)]
     {:action (if (and heavy? (not= reason :pressure-safe)) :defer :admit)
      :reason reason
      :launch-kind launch-kind
      :causality :multi-factor
      :pressure {:gate (:gate state)
                 :level (:pressure-level state)
                 :observation observation}
      :decay (assoc (:decay state)
                    :launch-cooldown-remaining-ms
                    (max 0 (- (:launch-cooldown-until-ms state 0) at-ms)))})))

(defn record-heavy-launch
  [policy state launch-kind at-ms]
  (if (contains? heavy-launch-kinds launch-kind)
    (-> state
        (assoc :last-heavy-launch-ms at-ms
               :launch-cooldown-until-ms
               (+ at-ms (:launch-cooldown-ms policy)))
        (with-decay at-ms))
    state))

(defn grant-mission-lease
  [policy {:keys [mission-id authority owner-token cwd scope-hash
                  launch-limit duration-ms now-ms]}]
  (let [lease-policy (:mission-lease policy)
        reason (cond
                 (not (contains? (:authorities lease-policy) authority))
                 :lease-authority-invalid

                 (or (not (int? launch-limit))
                     (not (pos? launch-limit))
                     (> launch-limit (:max-launches lease-policy)))
                 :lease-launch-budget-invalid

                 (or (not (int? duration-ms))
                     (not (pos? duration-ms))
                     (> duration-ms (:max-duration-ms lease-policy)))
                 :lease-duration-invalid

                 (or (not (string? mission-id))
                     (not (string? owner-token))
                     (not (string? cwd))
                     (not (string? scope-hash)))
                 :lease-identity-invalid

                 :else nil)]
    (if reason
      {:ok false :action :refuse :reason reason :source-unchanged true}
      {:ok true
       :lease {:mission-id mission-id
               :authority authority
               :owner-token owner-token
               :cwd cwd
               :scope-hash scope-hash
               :launch-limit launch-limit
               :launches-used 0
               :granted-at-ms now-ms
               :expires-at-ms (+ now-ms duration-ms)
               :active-child-pid nil
               :last-exit-at-ms nil
               :status :active}})))

(defn activate-mission-lease [state lease]
  (assoc state :active-mission
         (select-keys lease [:mission-id :owner-token :scope-hash
                             :expires-at-ms])))

(defn release-mission-lease [state mission-id]
  (if (= mission-id (get-in state [:active-mission :mission-id]))
    (dissoc state :active-mission)
    state))

(defn mission-admission-decision
  [policy state lease request at-ms]
  (let [observation (:observation state)
        sample-age-ms (- at-ms (:at-ms observation at-ms))
        pressure-stop? (or (= :blocked (:gate state))
                           (contains? #{:critical :red :elevated}
                                      (:raw-band observation)))
        reason
        (cond
          (not= :active (:status lease)) :lease-inactive
          (>= at-ms (:expires-at-ms lease)) :lease-expired
          (not= (:mission-id request) (:mission-id lease)) :lease-mission-mismatch
          (not= (:owner-token request) (:owner-token lease)) :lease-owner-mismatch
          (not= (:scope-hash request) (:scope-hash lease)) :lease-scope-mismatch
          (:active-child-pid lease) :mission-child-active
          (>= (:launches-used lease) (:launch-limit lease))
          :lease-launch-budget-exhausted
          pressure-stop? :host-pressure
          (not (:metrics-complete? observation)) :pressure-metrics-incomplete
          (> sample-age-ms (:max-sample-age-ms policy)) :pressure-sample-stale
          (and (:last-exit-at-ms lease)
               (< (:at-ms observation) (:last-exit-at-ms lease)))
          :post-exit-pressure-sample-required
          :else :pressure-safe)]
    {:action (if (= :pressure-safe reason) :admit :defer)
     :reason reason
     :mission-id (:mission-id lease)
     :owner-token (:owner-token lease)
     :scope-hash (:scope-hash lease)
     :launches-used (:launches-used lease)
     :launch-limit (:launch-limit lease)
     :pressure {:gate (:gate state)
                :level (:pressure-level state)
                :observation observation}
     :decay (:decay state)}))

(defn record-mission-launch [lease child-pid at-ms]
  (if (:active-child-pid lease)
    (assoc lease :status :invalid
           :error :mission-child-already-active)
    (assoc lease
           :active-child-pid child-pid
           :last-launch-at-ms at-ms
           :launches-used (inc (:launches-used lease)))))

(defn record-mission-exit [lease child-pid at-ms]
  (if (= child-pid (:active-child-pid lease))
    (assoc lease :active-child-pid nil :last-exit-at-ms at-ms)
    (assoc lease :status :invalid :error :mission-child-identity-mismatch)))

(defn- action-receipt
  [state process action reason]
  {:pid (:pid process)
   :ppid (:ppid process)
   :cwd (:cwd process)
   :ancestry (vec (:ancestry process))
   :action action
   :reason reason
   :pressure {:gate (:gate state) :level (:pressure-level state)}
   :decay (:decay state)})

(defn- live-agent-ancestor? [process]
  (or (:parent-agent-alive process)
      (some #(and (= :coding-agent (:role %)) (:alive %))
            (:ancestry process))))

(defn- dead-agent-ancestor-proven? [process]
  (and (:ancestry-verified process)
       (false? (:parent-agent-alive process))
       (some #(and (= :coding-agent (:role %)) (false? (:alive %)))
             (:ancestry process))
       (not (live-agent-ancestor? process))))

(defn- recovery-decision [policy state process]
  (case (:kind process)
    :semantic-provider
    (cond
      (live-agent-ancestor? process)
      (action-receipt state process :preserve :live-agent-provider)

      (and (dead-agent-ancestor-proven? process)
           (:provider-authority process)
           (:launch-identity-verified process))
      (action-receipt state process :reap :dead-parent-provider)

      :else
      (action-receipt state process :preserve :ownership-unproven))

    :heavy-analyzer
    (cond
      (not (:policy-owned process))
      (action-receipt state process :preserve :unmanaged-analyzer)

      (not (:launch-identity-verified process))
      (action-receipt state process :preserve :ownership-unproven)

      (not (:admission-owner process))
      (action-receipt state process :preserve :not-current-admission-owner)

      (< (:runtime-ms process 0)
         (get-in policy [:runaway-ms :heavy-analyzer]))
      (action-receipt state process :preserve :within-runtime-bound)

      (= :blocked (:gate state))
      (action-receipt state process :terminate :policy-owned-runaway)

      :else
      (action-receipt state process :preserve :host-pressure-not-active))

    (action-receipt state process :preserve :not-policy-target)))

(defn recovery-decisions
  [policy state processes]
  (mapv #(recovery-decision policy state %) processes))
