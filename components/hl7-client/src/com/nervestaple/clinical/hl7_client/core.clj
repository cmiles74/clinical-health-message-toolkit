(ns com.nervestaple.clinical.hl7-client.core
  (:require
   [clojure.string :as string]
   [com.nervestaple.clinical.log.interface :as log]
   [com.nervestaple.clinical.mllp.interface :as mllp]
   [com.nervestaple.clinical.hl7-client.persistent :as persistent])
  (:import
   [java.io BufferedReader InputStreamReader]
   [java.net Socket]))

(defn write-client
  [client-socket message]
  (let [input-stream (BufferedReader. (InputStreamReader.
                                       (.getInputStream client-socket)))
        output-stream (.getOutputStream client-socket)]

    ;; send the message
    (log/debug (str "-> " message))
    (mllp/write-stream output-stream message)
    (.flush output-stream)

    ;; read and return the response
    (log/debug "Reading response from server...")
    (let [response (mllp/read-stream input-stream)]
      (log/debug (str "<- " response "\n"))
      (log/debug "Response successfully read from server")
      response)))

(defn send-message
  [tcp-server tcp-port message]
  (log/info "Sending HL7v2 in MLLP envelope to server" tcp-server "on port" tcp-port)
  (try
    (log/debug "Opening connection to" tcp-server "on port" tcp-port)
    (let [client-socket (Socket. tcp-server tcp-port)]
      (log/debug "Connection to" (str tcp-server ":" tcp-port) "opened successfully")
      (try
        (log/debug "Writing message to the server" (str tcp-server ":" tcp-port))
        (let [response (write-client client-socket message)]
          (log/debug "Message successfully written and response received from server"
                     (str tcp-server ":" tcp-port))
          response)
        (catch Exception exception
          (log/warn "Couldn't send the message to the server"
                    (str tcp-server ":" tcp-port))
          (throw exception))
        (finally
          (log/debug "Closing client socket to server"
                     (str tcp-server ":" tcp-port))
          (.close client-socket)
          (log/debug "Client socket closed for server"
                     (str tcp-server ":" tcp-port)))))
    (catch Exception exception
      (log/warn "Couldn't open connection to" tcp-server "on port" tcp-port
                exception))))

(defn handle-hl7-send
  [handler]
  (let [tcp-server (:tcp-server handler)
        tcp-port (:tcp-port handler)
        message-key (or (:hl7-key handler) :message)]

    (fn [message]
      (try
        (let [message-out (string/trim (message message-key))
              response (send-message tcp-server tcp-port message-out)]
          (assoc-in message [:hl7-client-response] response))
        (catch Exception exception
          (log/warn "Failed to send HL7v2 with MLLP message to TCP server"
                    tcp-server "on port" tcp-port exception)
          (assoc-in message [:hl7-client-error] exception))))))

(defn handle-persistent-hl7-send
  ([handler]
   (handle-persistent-hl7-send handler nil))
  ([handler create-handler]
   (let [tcp-server (:tcp-server handler)
         tcp-port (:tcp-port handler)
         reconnect-delay (or (:reconnect-delay handler) 1000)
         message-key (or (:hl7-key handler) :message)]

     (try
       (let [socket-atom (atom nil)
             control-atom (atom true)
             reset-connection-fn
             (persistent/create-client tcp-server tcp-port reconnect-delay
                                       socket-atom control-atom)]
         (when create-handler
           (create-handler socket-atom control-atom reset-connection-fn))
         (fn [message]
           (try
             (let [message-out (string/trim (message message-key))
                   response (write-client @socket-atom message-out)]
               (assoc-in message [:hl7-client-response] response))
             (catch Exception exception
               (log/warn "Failed to send HL7v2 with MLLP message to TCP server"
                         tcp-server "on port" tcp-port exception)
               (reset-connection-fn)
               (assoc-in message [:hl7-client-error] exception)))))
       (catch Exception exception
         (log/warn "Failed to open persistent client connection to TCP server"
                   tcp-server "on port" tcp-port
                   exception)
         (log/debug exception))))))

(defn close-client
  [socket-atom control-atom]
  (reset! control-atom false)
  (.close @socket-atom))
