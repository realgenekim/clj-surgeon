#!/usr/bin/env bb
(ns run-selector-recovery-factorial
  (:require
   [babashka.fs :as fs]
   [babashka.process :as proc]
   [cheshire.core :as json]
   [clojure.java.io :as io]
   [clojure.string :as str])
  (:import
   (java.math BigInteger)
   (java.nio.charset StandardCharsets)
   (java.security MessageDigest)))

(defn env
  ([name] (System/getenv name))
  ([name fallback] (or (env name) fallback)))

(defn now-ms [] (System/currentTimeMillis))

(def repo-root
  (-> *file* fs/parent fs/parent fs/canonicalize str))
(def fixture-root (str (fs/path repo-root "bench/fixtures/selector_recovery")))
(def current-root
  (env "BENCH_CURRENT_ROOT"
       "/Users/genekim/src.local/clj-surgeon-selector-treatment"))
(def compact-root (env "BENCH_COMPACT_ROOT" repo-root))
(def current-commit
  (env "BENCH_CURRENT_COMMIT"
       "c8d0e4ca15fd2d0b5a3defab11528cc35ebeb5a5"))
(def compact-commit (env "BENCH_COMPACT_COMMIT"))
(def cohort (keyword (env "BENCH_COHORT" "learning")))
(def model (env "BENCH_MODEL" "gpt-5.6-sol"))
(def reasoning (env "BENCH_REASONING" "high"))
(def auth-file
  (env "CODEX_AUTH_FILE"
       (str (fs/path (System/getProperty "user.home") ".codex/auth.json"))))
(def result-root
  (or (env "BENCH_RESULT_DIR")
      (str (fs/create-temp-dir
             {:prefix "clj-surgeon-selector-factorial."}))))
(def corpus (str (fs/path result-root "corpus")))

(def decision-insertion
  (str "All listed owners are real snapshot evidence; ranking is "
       "non-authoritative, semantic selection among them is allowed, and the "
       "exact retry verifies the selection. "))

(def cell-config
  {:A {:prompt :current :result :current}
   :B {:prompt :decision :result :current}
   :C {:prompt :current :result :compact}
   :D {:prompt :decision :result :compact}})

(def frozen-hashes
  {:tasks "9405dbedb847a56ae24ac1e777dde7e8d86afa4cb1f94e3bd9708a2684d3637d"
   :schema "24acf3426c4e546c0f34959c1efc5a45719574e8e5c656a9d74b43c619195b85"})

(defn sha256-bytes [bytes]
  (format "%064x"
          (BigInteger. 1 (.digest (MessageDigest/getInstance "SHA-256") bytes))))

(defn sha256-text [text]
  (sha256-bytes (.getBytes text StandardCharsets/UTF_8)))

(defn sha256-file [file]
  (sha256-bytes (java.nio.file.Files/readAllBytes (fs/path file))))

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

(defn clean-worktree? [root]
  (str/blank? (:out (checked ["git" "status" "--porcelain"] {:dir root}))))

(defn ensure-inputs! []
  (doseq [command ["codex" "clojure" "bb" "git" "curl" "rg"]]
    (checked ["sh" "-c" (str "command -v " command)] {}))
  (when-not (#{:learning :release} cohort)
    (throw (ex-info "Unsupported factorial cohort" {:cohort cohort})))
  (when-not (fs/regular-file? auth-file)
    (throw (ex-info "Codex authentication file is missing"
                    {:auth-file auth-file})))
  (when-not (= current-commit (git-head current-root "HEAD"))
    (throw (ex-info "Current-result worktree is at the wrong commit"
                    {:expected current-commit
                     :actual (git-head current-root "HEAD")})))
  (when-not compact-commit
    (throw (ex-info "BENCH_COMPACT_COMMIT is required" {})))
  (when-not (= compact-commit (git-head compact-root "HEAD"))
    (throw (ex-info "Compact-result worktree is at the wrong commit"
                    {:expected compact-commit
                     :actual (git-head compact-root "HEAD")})))
  (doseq [root [current-root compact-root]]
    (when-not (clean-worktree? root)
      (throw (ex-info "Benchmark worktree must be clean" {:root root}))))
  (doseq [[name filename]
          [[:tasks (fs/path fixture-root "tasks.tsv")]
           [:schema (fs/path fixture-root "answer_schema.json")]]]
    (when-not (= (frozen-hashes name) (sha256-file filename))
      (throw (ex-info "Frozen fixture hash mismatch"
                      {:fixture name
                       :expected (frozen-hashes name)
                       :actual (sha256-file filename)})))))

(defn prepare-corpus! []
  (fs/create-dirs (fs/path corpus "src/clj_surgeon"))
  (fs/create-dirs (fs/path corpus "test/clj_surgeon"))
  (fs/copy (fs/path current-root "src/clj_surgeon/mcp_paths.clj")
           (fs/path corpus "src/clj_surgeon/mcp_paths.clj")
           {:replace-existing true})
  (fs/copy (fs/path current-root "test/clj_surgeon/mcp_contract_test.clj")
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
               (zipmap
                 [:task-id :file :requested-owner :expected-owner :semantic-goal]
                 (str/split line #"\t" 5))))))

(defn wait-ready! [shape process ready-file stderr-file]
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
                      {:shape shape :stderr (slurp stderr-file)}))

      (>= attempt 240)
      (throw (ex-info "MCP server did not become ready" {:shape shape}))

      :else
      (do (Thread/sleep 250) (recur (inc attempt))))))

(defn start-server! [shape root]
  (let [ready-file (str (fs/path result-root (str (name shape) "-ready.edn")))
        stdout-file (str (fs/path result-root (str (name shape) "-server.stdout")))
        stderr-file (str (fs/path result-root (str (name shape) "-server.stderr")))
        entrance (if (= :compact shape)
                   ["clojure" "-Sdeps" "{:paths [\"src\" \"bench\"]}"
                    "-X:clj-surgeon/mcp"
                    "selector-recovery-compact-server/start"]
                   ["clojure" "-X:clj-surgeon/mcp"])
        command
        (into entrance
              [":project-dir" (pr-str corpus)
               ":telemetry" ":full"
               ":telemetry-dir"
               (pr-str (str (fs/path result-root
                                     (str (name shape) "-telemetry"))))
               ":run-id" (pr-str (str "selector-factorial-" (name shape)))
               ":nrepl-port" ":none"
               ":port" "0"
               ":ready-file" (pr-str ready-file)])
        out (io/writer stdout-file)
        err (io/writer stderr-file)
        process (proc/process command {:dir root :out out :err err})
        url (wait-ready! shape process ready-file stderr-file)]
    (spit (str (fs/path result-root (str (name shape) "-url.txt")))
          (str url "\n"))
    {:shape shape :process process :out out :err err :url url}))

(defn stop-server! [{:keys [process out err]}]
  (when process
    (proc/destroy-tree process)
    (try @process (catch Exception _)))
  (when out (.close out))
  (when err (.close err)))

(defn prompt-text
  [{:keys [task-id file requested-owner semantic-goal]} prompt-variant]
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
       "available to you. Do not guess. "
       (when (= :decision prompt-variant) decision-insertion)
       "Use native search or bounded source reads only when the refusal result is "
       "insufficient. Then call inspect_clojure exactly once with the corrected exact "
       "owner. Do not outline, read the whole file, use Git history, use clj-surgeon "
       "CLI, or access anything outside this workspace. Stop after read_complete=true."
       "\n\nReturn only JSON that matches the required schema. Set task_id to the supplied "
       "id, selected_owner to the exact owner used in the successful retry, and "
       "read_complete to the successful receipt value.\n"))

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

(defn json-bytes [value]
  (count (.getBytes (json/generate-string value) StandardCharsets/UTF_8)))

(defn median [values]
  (let [ordered (vec (sort values))
        n (count ordered)
        midpoint (quot n 2)]
    (cond
      (zero? n) nil
      (odd? n) (nth ordered midpoint)
      :else (/ (+ (nth ordered (dec midpoint))
                  (nth ordered midpoint))
               2.0))))

(def columns
  [:run_id :task_id :cell :prompt_shape :result_shape :replicate :position
   :correct :wall_ms :decision_ms :exit_code :input_tokens
   :cached_input_tokens :output_tokens :reasoning_output_tokens :shell_calls
   :mcp_calls :first_owner :second_owner :second_read_complete :plan_id_present
   :prompt_bytes :prompt_sha256 :request_bytes :result_bytes
   :first_result_bytes :first_content_bytes :first_structured_bytes
   :second_request_bytes :decision_boundary_bytes])

(defn append-row! [row]
  (spit (str (fs/path result-root "runs.tsv"))
        (str (str/join "\t" (map #(get row %) columns)) "\n") :append true))

(defn run-cell!
  [task cell replicate position url]
  (let [{:keys [prompt result]} (cell-config cell)
        run-id (str (:task-id task) "-r" replicate "-p" position "-" (name cell))
        run-dir (str (fs/path result-root run-id))
        codex-home (str (fs/path run-dir "codex-home"))
        prompt-file (str (fs/path run-dir "prompt.md"))
        events-file (str (fs/path run-dir "events.jsonl"))
        stderr-file (str (fs/path run-dir "stderr.txt"))
        prompt-body (prompt-text task prompt)]
    (fs/create-dirs codex-home)
    (fs/create-sym-link (fs/path codex-home "auth.json") auth-file)
    (write-config! codex-home url)
    (spit prompt-file prompt-body)
    (let [command
          ["codex" "exec" "--json" "--ephemeral" "--ignore-rules"
           "--skip-git-repo-check" "--sandbox" "read-only" "--color" "never"
           "--output-schema" (str (fs/path result-root "answer_schema.json"))
           "-m" model "-c" (str "model_reasoning_effort=\"" reasoning "\"")
           "-C" corpus prompt-body]
          start (now-ms)
          process
          (proc/process command
                        {:dir corpus :in "" :out :pipe :err (io/file stderr-file)
                         :extra-env
                         {"PATH" "/opt/homebrew/bin:/usr/bin:/bin:/usr/sbin:/sbin"
                          "CODEX_HOME" codex-home}})]
      (with-open [reader (io/reader (:out process))
                  writer (io/writer events-file)]
        (doseq [line (line-seq reader)]
          (let [event (assoc (json/parse-string line true)
                             :captured_ms (now-ms))]
            (.write writer (json/generate-string event))
            (.write writer "\n")
            (.flush writer))))
      (let [{:keys [exit]} @process
            wall-ms (- (now-ms) start)
            events (read-events events-file)
            started (filterv #(mcp-event? "item.started" %) events)
            completed (filterv #(mcp-event? "item.completed" %) events)
            agent-text (or (some->> events
                                    (filter #(event? "item.completed"
                                                     "agent_message" %))
                                    last :item :text)
                           "")
            _ (spit (str (fs/path run-dir "final.json")) agent-text)
            usage (or (some->> events
                               (filter #(= "turn.completed" (:type %)))
                               last :usage)
                      {})
            first-owner
            (nested (first started) [:item :arguments :requests 0 :forms 0])
            second-owner
            (nested (second started)
                    [:item :arguments :requests 0 :forms 0]
                    [:item :arguments :retry 0 :owner])
            first-plan-id
            (nested (first completed)
                    [:item :result :structured_content :plan_id]
                    [:item :result :structuredContent :plan_id])
            first-result (get-in (first completed) [:item :result])
            first-structured
            (or (:structured_content first-result)
                (:structuredContent first-result))
            second-request (get-in (second started) [:item :arguments])
            first-result-bytes (json-bytes first-result)
            second-request-bytes (json-bytes second-request)
            second-complete
            (boolean
              (nested (second completed)
                      [:item :result :structured_content :read_complete]
                      [:item :result :structuredContent :read_complete]))
            decision-ms
            (- (or (:captured_ms (second started)) 0)
               (or (:captured_ms (first completed)) 0))
            final-value
            (try (json/parse-string agent-text true) (catch Exception _ nil))
            correct
            (and (zero? exit)
                 (= 2 (count started))
                 (= (:requested-owner task) first-owner)
                 (= (:expected-owner task) second-owner)
                 second-complete
                 (= (:task-id task) (:task_id final-value))
                 (= (:expected-owner task) (:selected_owner final-value))
                 (true? (:read_complete final-value))
                 (= (= :compact result) (boolean first-plan-id)))]
        {:run_id run-id
         :task_id (:task-id task)
         :cell (name cell)
         :prompt_shape (name prompt)
         :result_shape (name result)
         :replicate replicate
         :position position
         :correct correct
         :wall_ms wall-ms
         :decision_ms decision-ms
         :exit_code exit
         :input_tokens (or (:input_tokens usage) 0)
         :cached_input_tokens (or (:cached_input_tokens usage) 0)
         :output_tokens (or (:output_tokens usage) 0)
         :reasoning_output_tokens (or (:reasoning_output_tokens usage) 0)
         :shell_calls (count (filter #(event? "item.started"
                                              "command_execution" %)
                                     events))
         :mcp_calls (count started)
         :first_owner (or first-owner "")
         :second_owner (or second-owner "")
         :second_read_complete second-complete
         :plan_id_present (boolean first-plan-id)
         :prompt_bytes (count (.getBytes prompt-body StandardCharsets/UTF_8))
         :prompt_sha256 (sha256-text prompt-body)
         :request_bytes
         (reduce + 0 (map #(json-bytes (get-in % [:item :arguments])) started))
         :result_bytes
         (reduce + 0 (map #(json-bytes (get-in % [:item :result])) completed))
         :first_result_bytes first-result-bytes
         :first_content_bytes (json-bytes (:content first-result))
         :first_structured_bytes (json-bytes first-structured)
         :second_request_bytes second-request-bytes
         :decision_boundary_bytes (+ first-result-bytes second-request-bytes)}))))

(def learning-schedule
  [{:task-id "paths-rank1" :replicate 1 :cells [:A :B :D :C]}
   {:task-id "contract-rank7" :replicate 1 :cells [:C :D :B :A]}])

(def release-schedule
  [{:task-id "paths-rank1" :replicate 1 :cells [:A :B :D :C]}
   {:task-id "contract-rank7" :replicate 1 :cells [:C :D :B :A]}
   {:task-id "contract-rank7" :replicate 2 :cells [:D :A :C :B]}
   {:task-id "paths-rank1" :replicate 2 :cells [:B :C :A :D]}
   {:task-id "paths-rank1" :replicate 3 :cells [:C :D :B :A]}
   {:task-id "contract-rank7" :replicate 3 :cells [:A :B :D :C]}
   {:task-id "contract-rank7" :replicate 4 :cells [:B :C :A :D]}
   {:task-id "paths-rank1" :replicate 4 :cells [:D :A :C :B]}])

(defn schedule []
  (case cohort
    :learning learning-schedule
    :release release-schedule))

(defn cell-summary [rows]
  {:runs (count rows)
   :correct_runs (count (filter :correct rows))
   :median_wall_ms (median (map :wall_ms rows))
   :median_decision_ms (median (map :decision_ms rows))
   :total_shell_calls (reduce + (map :shell_calls rows))
   :median_input_tokens (median (map :input_tokens rows))
   :median_result_bytes (median (map :result_bytes rows))
   :median_decision_boundary_bytes (median (map :decision_boundary_bytes rows))})

(defn summarize-task [task-rows]
  (let [cells (into {}
                    (map (fn [[cell rows]]
                           [cell (cell-summary rows)]))
                    (group-by :cell task-rows))
        metric (fn [cell key] (get-in cells [(name cell) key]))
        effect
        (fn [key]
          (let [a (metric :A key)
                b (metric :B key)
                c (metric :C key)
                d (metric :D key)]
            (when (every? number? [a b c d])
              {:prompt_main (* 0.5 (+ (- b a) (- d c)))
               :shape_main (* 0.5 (+ (- c a) (- d b)))
               :interaction (- (- d c) (- b a))
               :product_d_minus_a (- d a)})))]
    {:cells cells
     :decision_ms_effects (effect :median_decision_ms)
     :wall_ms_effects (effect :median_wall_ms)
     :decision_boundary_byte_effects (effect :median_decision_boundary_bytes)
     :shell_call_effects (effect :total_shell_calls)}))

(defn summarize [rows]
  {:cohort (name cohort)
   :model model
   :reasoning reasoning
   :by_task
   (into {}
         (map (fn [[task-id task-rows]]
                [task-id (summarize-task task-rows)]))
         (group-by :task_id rows))})

(defn write-summary! [rows]
  (let [summary (summarize rows)
        rendered (json/generate-string summary {:pretty true})]
    (spit (str (fs/path result-root "summary.json")) rendered)
    (println rendered)
    summary))

(defn self-test! []
  (let [task {:task-id "paths-rank1"
              :file "src/clj_surgeon/mcp_paths.clj"
              :requested-owner "resolve-source-file"
              :expected-owner "resolve-source-path"
              :semantic-goal "Resolve a source file path."}
        current (prompt-text task :current)
        decision (prompt-text task :decision)]
    (assert (= 162 (count (.getBytes decision-insertion
                                     StandardCharsets/UTF_8))))
    (assert (= "9e451a24ca34382787fb36570f988701605dfc37568c82a54c9fa81e639cf404"
               (sha256-text decision-insertion)))
    (assert (= 162 (- (count (.getBytes decision StandardCharsets/UTF_8))
                      (count (.getBytes current StandardCharsets/UTF_8)))))
    (assert (= 8 (reduce + (map #(count (:cells %)) learning-schedule))))
    (assert (= 32 (reduce + (map #(count (:cells %)) release-schedule))))
    (doseq [task-id ["paths-rank1" "contract-rank7"]
            cell [:A :B :C :D]]
      (assert (= 4
                 (count (filter #(and (= task-id (:task-id %))
                                      (some #{cell} (:cells %)))
                                release-schedule)))))
    (json/parse-string (slurp (str (fs/path fixture-root "answer_schema.json"))))
    (println "selector recovery factorial self-test passed")))

(defn run-benchmark! []
  (ensure-inputs!)
  (when (and (fs/exists? result-root)
             (seq (fs/list-dir result-root)))
    (throw (ex-info "BENCH_RESULT_DIR must be empty" {:result-root result-root})))
  (fs/create-dirs result-root)
  (prepare-corpus!)
  (spit (str (fs/path result-root "runs.tsv"))
        (str (str/join "\t" (map name columns)) "\n"))
  (let [servers (atom [])]
    (try
      (let [current (start-server! :current current-root)
            compact (start-server! :compact compact-root)
            _ (reset! servers [current compact])
            urls {:current (:url current) :compact (:url compact)}
            tasks (into {} (map (juxt :task-id identity) (read-tasks)))
            rows
            (reduce
              (fn [all {:keys [task-id replicate cells]}]
                (reduce-kv
                  (fn [rows index cell]
                    (let [result-shape (get-in cell-config [cell :result])
                          row (run-cell! (tasks task-id) cell replicate (inc index)
                                         (urls result-shape))]
                      (append-row! row)
                      (conj rows row)))
                  all
                  (vec cells)))
              []
              (schedule))]
        (write-summary! rows)
        (println "\nRaw benchmark directory:" result-root))
      (finally
        (doseq [server @servers] (stop-server! server))))))

(case (first *command-line-args*)
  "--self-test" (self-test!)
  (run-benchmark!))
