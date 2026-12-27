(ns com.nervestaple.clinical.hl7-socket.core
  (:require
   [clojure.string :as string]
   [com.nervestaple.clinical.message-parser.interface :as parser]
   [com.nervestaple.clinical.log.interface :as log]
   [com.nervestaple.clinical.mllp.interface :as mllp]))

(defn mllp-hl7-socket-handler
  [client-name socket response-fn message-handler-fn]
  (try
    (let [input-stream (.getInputStream socket)
          output-stream (.getOutputStream socket)]
      (log/debug (str "Handling connection for client " client-name))

      ;; start reading messages from the socket's input stream
      (mllp/read-stream input-stream

                        ;; function to handle read message from socket
                        #(let [response (when response-fn (response-fn %))]            ;; compute the response message
                           (log/debug (str "-> " client-name ": ") %)
                           (when message-handler-fn
                             (message-handler-fn {:message % :response response}))     ;; call our message handler function
                           (when response
                             (log/debug (str "<- " client-name ": ") response)         ;; write the response to the socket
                             (mllp/write-stream output-stream response)))))
    (catch Exception exception
      (log/warn (str "!! Client " client-name " : Unexpected exception - "
                     (.getMessage exception))
                exception))))

(defn hl7-ack-error-message
  [options parsed-message error-code error-text]
  (let [accept-ack-type (parser/get-field-first-value parsed-message "MSH" 15)]
    (when-not (or (= "NE" accept-ack-type)
                  (= "ER" accept-ack-type))

      ;; we are returning an acknowledgement
      (parser/create-message (:delimiters parsed-message)
                      (parser/create-segment "MSH"
                                      (parser/create-field (parser/pr-delimiters (:delimiters parsed-message)))
                                      (parser/create-field [(:sending-app options)])
                                      (parser/create-field [(:sending-facility options)])
                                      (parser/get-field-first parsed-message "MSH" 3)
                                      (parser/get-field-first parsed-message "MSH" 4)
                                      (parser/create-field [(or (:message-id options)
                                                                (parser/format-timestamp))])
                                      (parser/create-field [])
                                      (parser/create-field ["ACK"])
                                      (parser/get-field-first parsed-message "MSH" 10)
                                      (parser/create-field [(:production-mode options)])
                                      (parser/create-field [(:version options)]))
                      (parser/create-segment "MSA"
                                      (parser/create-field ["AR"])  ;; application error
                                      (parser/get-field-first parsed-message "MSH" 10)
                                      (parser/create-field [error-text]))
                      (parser/create-segment "ERR"
                                            (parser/create-field [""])
                                            (parser/create-field [])
                                            (parser/create-field [error-code error-text "HL70357"])
                                            (parser/create-field ["E"]))))))

(defn hl7-ack-handler
  "Accepts a map of acknowledgement data and an incoming HL7 v2.x message.
   Parses the incoming message and combines that data with the acknowledgement
   map to create an acknowledgement message. That acknowledgement message is
   then returned."
  [ack-map message]
  (let [parsed-message (parser/parse message)
        message-time (parser/get-field-first-value parsed-message "MSH" 7)
        message-type (parser/get-field-first-value parsed-message "MSH" 9)
        message-id (parser/get-field-first-value parsed-message "MSH" 10)]
    (parser/str-message
     (cond
       (string/blank? message-time)
       (hl7-ack-error-message ack-map parsed-message "101" "No message time provided in MSH 7")

       (string/blank? message-type)
       (hl7-ack-error-message ack-map parsed-message "101" "No message type provided in MSH 9")

       (string/blank? message-id)
       (hl7-ack-error-message ack-map parsed-message "101" "No message control ID provided in MSH 10")

       :else
       (parser/ack-message ack-map "AA" parsed-message)))))

(defn mllp-hl7-ack-socket-handler
  [acknowledgement-map]
  (fn [client-name socket message-handler-fn]
    (mllp-hl7-socket-handler client-name
                             socket
                             (partial hl7-ack-handler acknowledgement-map)
                             message-handler-fn)))
