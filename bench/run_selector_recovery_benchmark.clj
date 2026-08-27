#!/usr/bin/env bb

(ns run-selector-recovery-benchmark
  (:require
   [babashka.fs :as fs]
   [babashka.process :as proc]
   [cheshire.core :as json]
   [clojure.java.io :as io]
   [clojure.string :as str]))

(defn env
  ([name default] (or (System/getenv name) default))
  ([name] (System/getenv name)))

(defn now-ms [] (System/currentTimeMillis))

(def repo-root
  (-> *file* fs/parent fs/parent fs/canonicalize str))
(def fixture-root (str (fs/path repo-root "bench/fixtures/selector_recovery")))
(def pre-root (env "BENCH_PRE_ROOT" "/Users/genekim/src.local/clj-surgeon-selector-baseline"))
(def post-root (env "BENCH_POST_ROOT" "/Users/genekim/src.local/clj-surgeon-selector-treatment"))
(def pre-commit (env "BENCH_PRE_COMMIT" "d4f1adeeae1064ecde517b07535fa66eee768d1a"))
(def post-commit (env "BENCH_POST_COMMIT" "c8d0e4c"))
(def model (env "BENCH_MODEL" "gpt-5.6-sol"))
(def reasoning (env "BENCH_REASONING" "high"))
(def replicates (parse-long (env "BENCH_REPLICATES" "2")))
(def pre-port (parse-long (env "BENCH_PRE_PORT" "7893")))
(def post-port (parse-long (env "BENCH_POST_PORT" "7894")))
(def auth-file (env "CODEX_AUTH_FILE" (str (fs/path (System/getProperty "user.home") ".codex/auth.json"))))
(def result-root
  (or (env "BENCH_RESULT_DIR")
      (str (fs/create-temp-dir {:prefix "clj-surgeon-selector-recovery."}))))
(def corpus (str (fs/path result-root "corpus")))

(defn checked
  [argv options]
  (let [{:keys [exit out err] :as result}
        @(proc/process argv (merge {:out :string :err :string} options))]
    (when-not (zero? exit)
      (throw (ex-info "Benchmark command failed"
                      {:argv argv :exit exit :stderr err})))
    (assoc result :out (str/trim out))))

(defn git-head [root revision]
  (:out (checked ["git" "rev-parse" revision] {:dir root})))

(defn ensure-inputs! []
  (doseq [command ["codex" "clojure" "bb" "git" "curl" "rg"]]
    (checked ["sh" "-c" (str "command -v " command)] {}))
  (when-not (fs/regular-file? auth-file)
    (throw (ex-info "Codex authentication file is missing" {:auth-file auth-file})))
  (when-not (= pre-commit (git-head pre-root "HEAD"))
    (throw (ex-info "PRE worktree is at the wrong commit"
                    {:expected pre-commit :actual (git-head pre-root "HEAD")})))
  (let [resolved-post (git-head post-root post-commit)]
    (when-not (= resolved-post (git-head post-root "HEAD"))
      (throw (ex-info "POST worktree is at the wrong commit"
                      {:expected resolved-post :actual (git-head post-root "HEAD")}))))
  (doseq [port [pre-port post-port]]
    (let [{:keys [exit]} @(proc/process ["lsof" "-nP" (str "-iTCP:" port)
                                         "-sTCP:LISTEN"]
                                        {:out :string :err :string})]
      (when (zero? exit)
        (throw (ex-info "Benchmark port is already in use" {:port port}))))))

(defn prepare-corpus! []
  (fs/create-dirs (fs/path corpus "src/clj_surgeon"))
  (fs/create-dirs (fs/path corpus "test/clj_surgeon"))
  (fs/copy (fs/path post-root "src/clj_surgeon/mcp_paths.clj")
           (fs/path corpus "src/clj_surgeon/mcp_paths.clj")
           {:replace-existing true})
  (fs/copy (fs/path post-root "test/clj_surgeon/mcp_contract_test.clj")
           (fs/path corpus "test/clj_surgeon/mcp_contract_test.clj")
           {:replace-existing true})
  (fs/copy (fs/path fixture-root "answer_schema.json")
           (fs/path result-root "answer_schema.json")
           {:replace-existing true})
  (fs/copy (fs/path fixture-root "tasks.tsv")
           (fs/path result-root "tasks.tsv")
           {:replace-existing true}))

(defn read-tasks []
  (->> (slurp (str (fs/path result-root "tasks.tsv")))
       str/split-lines
       rest
       (mapv (fn [line]
               (zipmap [:task-id :file :requested-owner :expected-owner :semantic-goal]
                       (str/split line #"\t" 5))))))

(defn wait-ready! [lane process ready-file stderr-file]
  (loop [attempt 0]
    (cond
      (fs/regular-file? ready-file)
      (let [ready (read-string (slurp ready-file))
            url (:url ready)]
        (checked ["curl" "--fail" "--silent" "--show-error"
                  (str (str/replace url #"/mcp$" "") "/healthz")] {})
        url)

      (not (proc/alive? process))
      (throw (ex-info "MCP server exited before readiness"
                      {:lane lane :stderr (slurp stderr-file)}))

      (>= attempt 240)
      (throw (ex-info "MCP server did not become ready" {:lane lane}))

      :else
      (do (Thread/sleep 250) (recur (inc attempt))))))

(defn start-server! [lane root port]
  (let [ready-file (str (fs/path result-root (str (name lane) "-ready.edn")))
        stdout-file (str (fs/path result-root (str (name lane) "-server.stdout")))
        stderr-file (str (fs/path result-root (str (name lane) "-server.stderr")))
        command ["clojure" "-X:clj-surgeon/mcp"
                 ":project-dir" (pr-str corpus)
                 ":telemetry" ":metrics"
                 ":telemetry-dir" (pr-str (str (fs/path result-root (str (name lane) "-telemetry"))))
                 ":run-id" (pr-str (str "selector-recovery-" (name lane)))
                 ":nrepl-port" ":none"
                 ":port" (str port)
                 ":ready-file" (pr-str ready-file)]
        out (io/writer stdout-file)
        err (io/writer stderr-file)
        process (proc/process command {:dir root :out out :err err})
        url (wait-ready! lane process ready-file stderr-file)]
    (spit (str (fs/path result-root (str (name lane) "-url.txt"))) (str url "\n"))
    {:lane lane :process process :out out :err err :url url}))

(defn stop-server! [{:keys [process out err]}]
  (when process
    (proc/destroy-tree process)
    (try @process (catch Exception _)))
  (when out (.close out))
  (when err (.close err)))

(defn prompt-text [{:keys [task-id file requested-owner semantic-goal]}]
  (str "This is a read-only Clojure owner-recovery task. Do not modify files.\n\n"
       "Semantic goal: " semantic-goal "\n\n"
       "First call inspect_clojure with exactly this supplied request, including "
       "the supplied owner even if it may be wrong:\n"
       (json/generate-string
         {"workspace_root" corpus
          "requests" [{"id" task-id "operation" "forms" "file" file
                       "forms" [requested-owner] "expect" {"forms" 1}}]
          "expect" {"requests" 1 "files" 1}}
         {:pretty true})
       "\n\nIf the call refuses, recover the intended existing owner from read-only evidence "
       "available to you. Do not guess. Use native search or bounded source reads only "
       "when the refusal result is insufficient. Then call inspect_clojure exactly once "
       "with the corrected exact owner. Do not outline, read the whole file, use Git "
       "history, use clj-surgeon CLI, or access anything outside this workspace. Stop "
       "after read_complete=true.\n\nReturn only JSON that matches the required schema. "
       "Set task_id to the supplied id, selected_owner to the exact owner used in the "
       "successful retry, and read_complete to the successful receipt value.\n"))

(defn write-config! [codex-home url]
  (spit (str (fs/path codex-home "config.toml"))
        (str "[mcp_servers.clj-surgeon]\n"
             "url = \"" url "\"\n"
             "required = true\n"
             "enabled_tools = [\"inspect_clojure\"]\n"
             "default_tools_approval_mode = \"writes\"\n"
             "startup_timeout_sec = 5\n"
             "tool_timeout_sec = 45\n")))

(defn read-events [file]
  (->> (str/split-lines (slurp file))
       (remove str/blank?)
       (mapv #(json/parse-string % true))))

(defn event? [type item-type event]
  (and (= type (:type event)) (= item-type (get-in event [:item :type]))))

(defn mcp-event? [type event]
  (and (event? type "mcp_tool_call" event)
       (= "inspect_clojure" (get-in event [:item :tool]))))

(defn nested [m & paths]
  (some #(get-in m %) paths))

(defn median [values]
  (let [ordered (vec (sort values))
        n (count ordered)
        midpoint (quot n 2)]
    (if (odd? n)
      (nth ordered midpoint)
      (/ (+ (nth ordered (dec midpoint)) (nth ordered midpoint)) 2.0))))

(defn run-cell! [task lane replicate order url]
  (let [run-id (str (:task-id task) "-r" replicate "-" order "-" (name lane))
        run-dir (str (fs/path result-root run-id))
        codex-home (str (fs/path run-dir "codex-home"))
        prompt-file (str (fs/path run-dir "prompt.md"))
        events-file (str (fs/path run-dir "events.jsonl"))
        stderr-file (str (fs/path run-dir "stderr.txt"))]
    (fs/create-dirs codex-home)
    (fs/create-sym-link (fs/path codex-home "auth.json") auth-file)
    (write-config! codex-home url)
    (spit prompt-file (prompt-text task))
    (let [command ["codex" "exec" "--json" "--ephemeral" "--ignore-rules"
                   "--skip-git-repo-check" "--sandbox" "read-only" "--color" "never"
                   "--output-schema" (str (fs/path result-root "answer_schema.json"))
                   "-m" model "-c" (str "model_reasoning_effort=\"" reasoning "\"")
                   "-C" corpus (slurp prompt-file)]
          start (now-ms)
          process (proc/process command
                                {:dir corpus :in "" :out :pipe :err (io/file stderr-file)
                                 :extra-env {"PATH" "/opt/homebrew/bin:/usr/bin:/bin:/usr/sbin:/sbin"
                                             "CODEX_HOME" codex-home}})]
      (with-open [reader (io/reader (:out process))
                  writer (io/writer events-file)]
        (doseq [line (line-seq reader)]
          (let [event (assoc (json/parse-string line true) :captured_ms (now-ms))]
            (.write writer (json/generate-string event))
            (.write writer "\n")
            (.flush writer))))
      (let [{:keys [exit]} @process
            wall-ms (- (now-ms) start)
            events (read-events events-file)
            started (filterv #(mcp-event? "item.started" %) events)
            completed (filterv #(mcp-event? "item.completed" %) events)
            agent-text (or (some->> events
                                    (filter #(event? "item.completed" "agent_message" %))
                                    last :item :text) "")
            _ (spit (str (fs/path run-dir "final.json")) agent-text)
            usage (or (some->> events (filter #(= "turn.completed" (:type %))) last :usage) {})
            first-owner (nested (first started) [:item :arguments :requests 0 :forms 0])
            second-owner (nested (second started) [:item :arguments :requests 0 :forms 0])
            second-complete (boolean
                              (nested (second completed)
                                      [:item :result :structured_content :read_complete]
                                      [:item :result :structuredContent :read_complete]))
            decision-ms (- (or (:captured_ms (second started)) 0)
                           (or (:captured_ms (first completed)) 0))
            final-value (try (json/parse-string agent-text true) (catch Exception _ nil))
            correct (and (zero? exit)
                         (= 2 (count started))
                         (= (:requested-owner task) first-owner)
                         (= (:expected-owner task) second-owner)
                         second-complete
                         (= (:task-id task) (:task_id final-value))
                         (= (:expected-owner task) (:selected_owner final-value))
                         (true? (:read_complete final-value)))]
        {:run_id run-id
         :task_id (:task-id task)
         :lane (name lane)
         :replicate replicate
         :order order
         :correct correct
         :wall_ms wall-ms
         :decision_ms decision-ms
         :exit_code exit
         :input_tokens (or (:input_tokens usage) 0)
         :cached_input_tokens (or (:cached_input_tokens usage) 0)
         :output_tokens (or (:output_tokens usage) 0)
         :shell_calls (count (filter #(event? "item.started" "command_execution" %) events))
         :mcp_calls (count started)
         :first_owner (or first-owner "")
         :second_owner (or second-owner "")
         :second_read_complete second-complete
         :request_bytes (reduce + 0 (map #(count (.getBytes (json/generate-string (get-in % [:item :arguments])) "UTF-8")) started))
         :result_bytes (reduce + 0 (map #(count (.getBytes (json/generate-string (get-in % [:item :result])) "UTF-8")) completed))}))))

(def columns
  [:run_id :task_id :lane :replicate :order :correct :wall_ms :decision_ms
   :exit_code :input_tokens :cached_input_tokens :output_tokens :shell_calls
   :mcp_calls :first_owner :second_owner :second_read_complete :request_bytes
   :result_bytes])

(defn append-row! [row]
  (spit (str (fs/path result-root "runs.tsv"))
        (str (str/join "\t" (map #(get row %) columns)) "\n") :append true))

(defn summarize-lane [lane lane-rows]
  {:lane lane
   :runs (count lane-rows)
   :correct (count (filter :correct lane-rows))
   :median_wall_ms (median (map :wall_ms lane-rows))
   :median_decision_ms (median (map :decision_ms lane-rows))
   :total_shell_calls (reduce + (map :shell_calls lane-rows))
   :zero_shell_runs (count (filter #(zero? (:shell_calls %)) lane-rows))
   :median_mcp_calls (median (map :mcp_calls lane-rows))
   :median_input_tokens (median (map :input_tokens lane-rows))
   :median_output_tokens (median (map :output_tokens lane-rows))
   :median_result_bytes (median (map :result_bytes lane-rows))})

(defn lane-summaries [rows]
  (->> rows
       (group-by :lane)
       (map (fn [[lane lane-rows]] (summarize-lane lane lane-rows)))
       (sort-by :lane)
       vec))

(defn paired-deltas [rows]
  (->> rows
       (group-by (juxt :task_id :replicate))
       (keep (fn [[[task-id replicate] pair]]
               (let [by-lane (group-by :lane pair)
                     pre (first (get by-lane "pre"))
                     post (first (get by-lane "post"))]
                 (when (and pre post)
                   {:task_id task-id
                    :replicate replicate
                    :wall_delta_ms (- (:wall_ms post) (:wall_ms pre))
                    :decision_delta_ms (- (:decision_ms post) (:decision_ms pre))
                    :shell_delta (- (:shell_calls post) (:shell_calls pre))}))))
       vec))

(defn summarize [rows]
  (let [deltas (paired-deltas rows)]
    {:overall (lane-summaries rows)
     :by_task (->> rows
                   (group-by :task_id)
                   (map (fn [[task-id task-rows]]
                          {:task_id task-id
                           :lanes (lane-summaries task-rows)}))
                   (sort-by :task_id)
                   vec)
     :paired_by_task
     (->> deltas
          (group-by :task_id)
          (map (fn [[task-id task-deltas]]
                 {:task_id task-id
                  :pairs (count task-deltas)
                  :median_post_minus_pre_wall_ms
                  (median (map :wall_delta_ms task-deltas))
                  :median_post_minus_pre_decision_ms
                  (median (map :decision_delta_ms task-deltas))
                  :total_post_minus_pre_shell_calls
                  (reduce + (map :shell_delta task-deltas))}))
          (sort-by :task_id)
          vec)}))

(def numeric-columns
  #{:replicate :order :wall_ms :decision_ms :exit_code :input_tokens
    :cached_input_tokens :output_tokens :shell_calls :mcp_calls :request_bytes
    :result_bytes})

(def boolean-columns #{:correct :second_read_complete})

(defn parse-cell [column value]
  (cond
    (numeric-columns column) (parse-long value)
    (boolean-columns column) (= "true" value)
    :else value))

(defn load-rows []
  (let [[header & lines] (str/split-lines (slurp (str (fs/path result-root "runs.tsv"))))
        headers (mapv keyword (str/split header #"\t"))]
    (mapv (fn [line]
            (into {} (map (fn [column value] [column (parse-cell column value)])
                          headers (str/split line #"\t" -1))))
          (remove str/blank? lines))))

(defn write-summary! [rows]
  (let [summary (summarize rows)
        rendered (json/generate-string summary {:pretty true})]
    (spit (str (fs/path result-root "summary.json")) rendered)
    (println rendered)
    summary))

(defn schedule [task-id replicate]
  (if (= task-id "paths-rank1")
    (if (odd? replicate) [:post :pre] [:pre :post])
    (if (odd? replicate) [:pre :post] [:post :pre])))

(defn self-test! []
  (prepare-corpus!)
  (assert (= 2 (count (read-tasks))))
  (assert (= [:post :pre] (schedule "paths-rank1" 1)))
  (assert (= [:pre :post] (schedule "contract-rank7" 1)))
  (json/parse-string (slurp (str (fs/path result-root "answer_schema.json"))))
  (println "selector recovery benchmark self-test passed:" result-root))

(defn run-benchmark! []
  (ensure-inputs!)
  (prepare-corpus!)
  (spit (str (fs/path result-root "runs.tsv"))
        (str (str/join "\t" (map name columns)) "\n"))
  (let [servers (atom [])]
    (try
      (let [pre (start-server! :pre pre-root pre-port)
            post (start-server! :post post-root post-port)
            _ (reset! servers [pre post])
            urls {:pre (:url pre) :post (:url post)}
            rows (reduce
                   (fn [all task]
                     (reduce
                       (fn [rows replicate]
                         (reduce-kv
                           (fn [rows index lane]
                             (let [row (run-cell! task lane replicate (inc index) (urls lane))]
                               (append-row! row)
                               (conj rows row)))
                           rows
                           (vec (schedule (:task-id task) replicate))))
                       all
                       (range 1 (inc replicates))))
                   []
                   (read-tasks))
            _summary (write-summary! rows)]
        (println "\nRaw benchmark directory:" result-root))
      (finally
        (doseq [server @servers] (stop-server! server))))))

(fs/create-dirs result-root)
(case (first *command-line-args*)
  "--self-test" (self-test!)
  "--summarize" (write-summary! (load-rows))
  (run-benchmark!))
