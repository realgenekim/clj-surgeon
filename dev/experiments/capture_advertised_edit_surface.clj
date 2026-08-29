(ns capture-advertised-edit-surface
  "Capture the actual tools/list projection from one isolated MCP server."
  (:require
   [cheshire.core :as json]
   [clj-surgeon.mcp-recovery :as recovery]
   [clojure.java.io :as io])
  (:import
   (java.nio.file Files StandardCopyOption)))

(def receipt-schema "clj-surgeon.advertised-edit-surface.v1")

(defn- parse-pairs [args]
  (when (odd? (count args))
    (throw (ex-info "Expected --key value pairs" {:args args})))
  (into {} (map (fn [[key value]] [(keyword (subs key 2)) value]))
        (partition 2 args)))

(defn- write-json-atomically! [output value]
  (let [target (io/file output)
        _ (some-> target .getParentFile .mkdirs)
        temporary (io/file (str output ".tmp."
                                (.pid (java.lang.ProcessHandle/current))))]
    (spit temporary (str (json/generate-string value {:pretty true}) "\n"))
    (Files/move (.toPath temporary)
                (.toPath target)
                (into-array StandardCopyOption
                            [StandardCopyOption/ATOMIC_MOVE
                             StandardCopyOption/REPLACE_EXISTING]))))

(defn capture! [url]
  (let [session (recovery/open-session! url)
        response (recovery/request! session "tools/list" {})
        tools (:tools response)
        tool-names (mapv :name tools)
        edit-tools (filterv #(= "edit_clojure" (:name %)) tools)]
    (when-not (= ["inspect_clojure" "apply_clojure_changes" "edit_clojure"
                  "transform_clojure"]
                 tool-names)
      (throw (ex-info "Actual MCP advertisement is not the canonical surface"
                      {:tool-names tool-names})))
    (when-not (= 1 (count edit-tools))
      (throw (ex-info "Actual MCP advertisement lacks one exact edit tool"
                      {:tool-names tool-names
                       :edit-tool-count (count edit-tools)})))
    {:schema receipt-schema
     :ok true
     :observation-source {:kind "mcp-streamable-http"
                          :method "tools/list"
                          :protocol-version recovery/protocol-version}
     :url url
     :tool-names tool-names
     :selected-tool-name "edit_clojure"
     :tool (first edit-tools)}))

(defn -main [& args]
  (let [{:keys [url output]} (parse-pairs args)]
    (when-not (and url output)
      (throw (ex-info "--url and --output are required" {})))
    (let [receipt (capture! url)]
      (write-json-atomically! output receipt)
      (println (json/generate-string
                 (select-keys receipt [:ok :schema :tool-names]))))))

(apply -main *command-line-args*)
