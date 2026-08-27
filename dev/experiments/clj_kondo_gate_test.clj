#!/usr/bin/env bb
(ns clj-kondo-gate-test
  (:require [babashka.fs :as fs]
            [cheshire.core :as json]
            [clojure.java.io :as io]
            [clojure.string :as str])
  (:import [java.lang ProcessHandle]
           [java.nio.channels FileChannel]
           [java.nio.file OpenOption Path StandardOpenOption]))

(def script (str (fs/absolutize "dev/experiments/clj_kondo_gate.py")))
(def python (or (fs/which "python3") (throw (ex-info "python3 missing" {}))))
(def bb (or (fs/which "bb") (throw (ex-info "bb missing" {}))))

(defn fail! [message data]
  (throw (ex-info message data)))

(defn check! [truth message data]
  (when-not truth (fail! message data)))

(defn process
  ([cwd command] (process cwd command {}))
  ([cwd command {:keys [redirect-error?]}]
   (let [builder (doto (ProcessBuilder. ^java.util.List (mapv str command))
                   (.directory (io/file (str cwd))))]
     (when redirect-error? (.redirectErrorStream builder true))
     (.start builder))))

(defn await [^Process child timeout-ms]
  (when-not (.waitFor child timeout-ms java.util.concurrent.TimeUnit/MILLISECONDS)
    (.destroyForcibly child)
    (fail! "child timed out" {:pid (.pid child) :timeout_ms timeout-ms}))
  {:exit (.exitValue child)
   :out (slurp (.getInputStream child))
   :err (slurp (.getErrorStream child))})

(defn wait-until [timeout-ms f]
  (let [deadline (+ (System/nanoTime) (* timeout-ms 1000000))]
    (loop []
      (cond
        (f) true
        (< (System/nanoTime) deadline) (do (Thread/sleep 10) (recur))
        :else false))))

(def analyzer-code
  (str "import os,sys,time\n"
       "label,path,hold=sys.argv[1],sys.argv[2],float(sys.argv[3])\n"
       "with open(path,'a') as f: f.write(f'{label}\\tstart\\t{time.monotonic_ns()}\\t{os.getpid()}\\n')\n"
       "time.sleep(hold)\n"
       "with open(path,'a') as f: f.write(f'{label}\\tend\\t{time.monotonic_ns()}\\t{os.getpid()}\\n')\n"))

(defn gated-command [lock timeout-ms entrance analyzer-args]
  (into [python script "--lock" lock "--timeout-ms" timeout-ms
         "--entrance" entrance "--"]
        analyzer-args))

(defn event-map [path]
  (->> (str/split-lines (slurp path))
       (map #(str/split % #"\t"))
       (reduce (fn [result [label event timestamp pid]]
                 (assoc-in result [label (keyword event)]
                           {:ns (parse-long timestamp) :pid (parse-long pid)}))
               {})))

(defn owner-contains? [lock entrance]
  (and (fs/exists? lock)
       (str/includes? (slurp lock) (str "\"entrance\": \"" entrance "\""))))

(defn run-cross-repository-case! [root]
  (let [lock (str root "/gate.lock")
        events (str root "/events.tsv")
        repo-a (fs/create-dirs (str root "/repo-a"))
        repo-b (fs/create-dirs (str root "/repo-b"))
        first (process repo-a (gated-command lock 2000 "repo-a"
                                             [python "-c" analyzer-code "a" events "0.30"]))]
    (check! (wait-until 1000 #(owner-contains? lock "repo-a"))
            "first owner evidence missing" {:lock lock})
    (let [second (process repo-b (gated-command lock 2000 "repo-b"
                                                [python "-c" analyzer-code "b" events "0.05"]))
          a-result (await first 3000)
          b-result (await second 3000)
          intervals (event-map events)]
      (check! (and (zero? (:exit a-result)) (zero? (:exit b-result)))
              "cross-repository process failed" {:a a-result :b b-result})
      (check! (<= (get-in intervals ["a" :end :ns])
                  (get-in intervals ["b" :start :ns]))
              "gated analyzer intervals overlapped" {:intervals intervals})
      {:case :cross-repository-serialization
       :ok true
       :max_concurrent 1
       :owner_evidence (select-keys (json/parse-string (slurp lock) true)
                                    [:pid :cwd :entrance :executable])})))

(defn run-timeout-case! [root]
  (let [lock (str root "/timeout.lock")
        events (str root "/timeout-events.tsv")
        holder (process root (gated-command lock 2000 "timeout-holder"
                                            [python "-c" analyzer-code "holder" events "0.35"]))]
    (check! (wait-until 1000 #(owner-contains? lock "timeout-holder"))
            "timeout holder did not acquire" {})
    (let [waiter (process root (gated-command lock 100 "timeout-waiter" ["/usr/bin/true"]))
          result (await waiter 1000)]
      (check! (= 75 (:exit result)) "waiter did not time out" result)
      (check! (str/includes? (:err result) "clj-kondo-admission-timeout")
              "typed timeout evidence missing" result)
      (await holder 2000)
      {:case :bounded-timeout :ok true :exit 75 :child_started false})))

(defn run-waiter-cancel-case! [root]
  (let [lock (str root "/cancel.lock")
        events (str root "/cancel-events.tsv")
        holder (process root (gated-command lock 2000 "cancel-holder"
                                            [python "-c" analyzer-code "holder" events "0.35"]))]
    (check! (wait-until 1000 #(owner-contains? lock "cancel-holder"))
            "cancel holder did not acquire" {})
    (let [waiter (process root (gated-command lock 2000 "cancel-waiter"
                                              [python "-c" analyzer-code "waiter" events "0.05"]))]
      (Thread/sleep 60)
      (.destroyForcibly waiter)
      (.waitFor waiter 1000 java.util.concurrent.TimeUnit/MILLISECONDS)
      (await holder 2000)
      (check! (not (str/includes? (slurp events) "waiter"))
              "cancelled waiter started analyzer" {:events (slurp events)})
      {:case :waiting-cancellation :ok true :child_started false})))

(defn run-owner-death-case! [root]
  (let [lock (str root "/death.lock")
        holder (process root (gated-command lock 2000 "doomed-owner"
                                            ["/bin/sleep" "30"]))]
    (check! (wait-until 1000 #(owner-contains? lock "doomed-owner"))
            "doomed owner did not acquire" {})
    (.destroyForcibly holder)
    (.waitFor holder 1000 java.util.concurrent.TimeUnit/MILLISECONDS)
    (let [successor (process root (gated-command lock 500 "successor" ["/usr/bin/true"]))
          result (await successor 1000)]
      (check! (zero? (:exit result)) "stale lock survived owner death" result)
      {:case :owner-death :ok true :stale_lock false})))

(defn kill-tree! [^Process process]
  (doseq [child (reverse (vec (.toList (.descendants (.toHandle process)))))]
    (.destroyForcibly child))
  (.destroyForcibly process)
  (.waitFor process 1000 java.util.concurrent.TimeUnit/MILLISECONDS))

(defn pid-alive? [pid]
  (let [handle (ProcessHandle/of pid)]
    (and (.isPresent handle) (.isAlive (.get handle)))))

(defn run-process-tree-case! [root]
  (let [lock (str root "/tree.lock")
        child-pid-file (str root "/descendant.pid")
        code (str "import subprocess,sys,time\n"
                  "p=subprocess.Popen(['/bin/sleep','30'])\n"
                  "open(sys.argv[1],'w').write(str(p.pid))\n"
                  "p.wait()\n")
        owner (process root (gated-command lock 2000 "tree-owner"
                                           [python "-c" code child-pid-file]))]
    (check! (wait-until 1000 #(fs/exists? child-pid-file))
            "fake analyzer descendant missing" {})
    (let [descendant-pid (parse-long (str/trim (slurp child-pid-file)))]
      (kill-tree! owner)
      (check! (wait-until 1000 #(not (pid-alive? descendant-pid)))
              "descendant survived caller cleanup" {:pid descendant-pid})
      (let [successor (await (process root (gated-command lock 500 "tree-successor"
                                                          ["/usr/bin/true"])) 1000)]
        (check! (zero? (:exit successor)) "tree successor blocked" successor)
        {:case :process-tree-cleanup :ok true :descendant_alive false}))))

(defn run-direct-bypass-case! [root]
  (let [lock (str root "/bypass.lock")
        events (str root "/bypass-events.tsv")
        gated (process root (gated-command lock 2000 "gated"
                                           [python "-c" analyzer-code "gated" events "0.30"]))]
    (check! (wait-until 1000 #(owner-contains? lock "gated"))
            "gated holder missing" {})
    (let [direct (process root [python "-c" analyzer-code "direct-homebrew-bypass" events "0.05"])]
      (await direct 1000)
      (await gated 2000)
      (let [intervals (event-map events)
            overlap? (< (get-in intervals ["direct-homebrew-bypass" :start :ns])
                        (get-in intervals ["gated" :end :ns]))]
        (check! overlap? "direct bypass unexpectedly serialized" {:intervals intervals})
        {:case :direct-absolute-bypass :ok true
         :authority false :overlap_observed true}))))

(defn run-exec-equivalence-case! [root]
  (let [lock (str root "/equivalence.lock")
        code (str "import os,sys\n"
                  "print(os.getcwd())\n"
                  "print('|'.join(sys.argv[1:]))\n"
                  "print(os.environ.get('PATH',''))\n"
                  "print('diagnostic', file=sys.stderr)\n"
                  "raise SystemExit(17)\n")
        command [python "-c" code "alpha" "beta gamma"]
        direct (await (process root command) 1000)
        gated (await (process root (gated-command lock 500 "equivalence" command)) 1000)]
    (check! (= direct gated) "wrapper changed analyzer process evidence"
            {:direct direct :gated gated})
    {:case :exec-equivalence :ok true
     :cwd true :argv true :environment_projection true
     :exit 17 :stdout true :stderr true}))

(defn median [values]
  (nth (vec (sort values)) (quot (count values) 2)))

(defn elapsed-ms [f]
  (let [started (System/nanoTime)]
    (f)
    (/ (- (System/nanoTime) started) 1000000.0)))

(defn run-wrapper-overhead-case! [root]
  (let [lock (str root "/overhead.lock")
        samples 11
        direct (repeatedly samples
                           #(elapsed-ms (fn []
                                          (await (process root ["/usr/bin/true"]) 1000))))
        gated (repeatedly samples
                          #(elapsed-ms (fn []
                                         (await (process root
                                                         (gated-command lock 500 "overhead"
                                                                        ["/usr/bin/true"]))
                                                1000))))
        direct-p50 (median direct)
        gated-p50 (median gated)]
    {:case :wrapper-overhead :ok true :samples samples
     :direct_p50_ms direct-p50 :gated_p50_ms gated-p50
     :added_p50_ms (- gated-p50 direct-p50)}))

(defn java-lock-role! [lock marker hold-ms]
  (let [options (into-array OpenOption [StandardOpenOption/CREATE
                                        StandardOpenOption/READ
                                        StandardOpenOption/WRITE])]
    (with-open [channel (FileChannel/open (Path/of lock (make-array String 0)) options)
                lock-token (.lock channel)]
      (spit marker "acquired")
      (Thread/sleep hold-ms))))

(defn run-java-interoperability-case! [root]
  (let [lock (str root "/interop.lock")
        marker (str root "/interop.acquired")
        java-holder (process root [bb (str (fs/absolutize *file*))
                                   "--java-lock-role" lock marker "350"])]
    (check! (wait-until 1000 #(fs/exists? marker))
            "Java holder did not acquire" {})
    (let [blocked (await (process root (gated-command lock 100 "python-lockf"
                                                      ["/usr/bin/true"])) 1000)]
      (await java-holder 1000)
      (check! (= 75 (:exit blocked)) "Java and Python locks did not interoperate" blocked)
      {:case :java-python-lock-interoperability :ok true})))

(defn java-parent-role! [lock child-pid-file]
  (let [options (into-array OpenOption [StandardOpenOption/CREATE
                                        StandardOpenOption/READ
                                        StandardOpenOption/WRITE])]
    (with-open [channel (FileChannel/open (Path/of lock (make-array String 0)) options)
                lock-token (.lock channel)]
      (let [child (.start (ProcessBuilder. ^java.util.List ["/bin/sleep" "30"]))]
        (spit child-pid-file (str (.pid child)))
        (Thread/sleep 30000)))))

(defn run-java-parent-death-falsifier! [root]
  (let [lock (str root "/java-parent.lock")
        child-pid-file (str root "/java-child.pid")
        parent (process root [bb (str (fs/absolutize *file*))
                              "--java-parent-role" lock child-pid-file])]
    (check! (wait-until 1000 #(fs/exists? child-pid-file))
            "Java supervisor child missing" {})
    (let [child-pid (parse-long (str/trim (slurp child-pid-file)))]
      (.destroyForcibly parent)
      (.waitFor parent 1000 java.util.concurrent.TimeUnit/MILLISECONDS)
      (let [child-handle (.orElseThrow (ProcessHandle/of child-pid))
            successor (await (process root (gated-command lock 500 "post-java-crash"
                                                          ["/usr/bin/true"])) 1000)
            child-alive (.isAlive child-handle)]
        (.destroyForcibly child-handle)
        (check! (and child-alive (zero? (:exit successor)))
                "Java parent-death hazard was not reproduced"
                {:child_alive child-alive :successor successor})
        {:case :java-parent-death-falsifier :ok true
         :parent_died true :analyzer_survived true :second_admitted true}))))

(defn run-suite! []
  (let [root (str (fs/create-temp-dir {:prefix "clj-kondo-gate-"}))
        results [(run-cross-repository-case! root)
                 (run-timeout-case! root)
                 (run-waiter-cancel-case! root)
                 (run-owner-death-case! root)
                 (run-process-tree-case! root)
                 (run-direct-bypass-case! root)
                 (run-exec-equivalence-case! root)
                 (run-wrapper-overhead-case! root)
                 (run-java-interoperability-case! root)
                 (run-java-parent-death-falsifier! root)]]
    (prn {:ok true :cases results})
    (fs/delete-tree root)))

(case (first *command-line-args*)
  "--java-lock-role" (java-lock-role! (second *command-line-args*)
                                      (nth *command-line-args* 2)
                                      (parse-long (nth *command-line-args* 3)))
  "--java-parent-role" (java-parent-role! (second *command-line-args*)
                                          (nth *command-line-args* 2))
  (run-suite!))
