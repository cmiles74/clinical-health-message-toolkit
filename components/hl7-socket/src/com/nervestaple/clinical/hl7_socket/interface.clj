(ns com.nervestaple.clinical.hl7-socket.interface
  (:require
   [com.nervestaple.clinical.hl7-socket.core :as core]))

(defn mllp-hl7-socket-handler
  "Accepts a client name, a client Socket, a function for responding to
  received messages and, optionally, a function that will handle received
  messages. Listens for ming MLLP messages that are wrapping HL7 v2.x content
  and unwraps those messages and then provides them to the provided message
  handling function."
  ([client-name socket response-fn]
   (core/mllp-hl7-socket-handler client-name socket response-fn nil))
  ([client-name socket response-fn message-handler-fn]
   (core/mllp-hl7-socket-handler client-name socket response-fn message-handler-fn)))

(defn mllp-hl7-ack-socket-handler
  "Accepts a map of data used to generate and acknowledgement message. Returns
  a function that accepts client name, client Socket, and a message handler
  function. This function listens for incoming MLLP messages that are wrapping
  HL7 v2.x content, unwraps those messages, generates and sends an
  acknowledgement (also HL7 v2.x wrapped in MLLP) and then passes unwrapped
  message to the message handler function for further processing. The map used
  to create the acknowledgement message should have the following keys:

  * :sending-app       Application sending the acknowledgement
  * :sending-facility  Facility of the sending application
  * :production-mode   HL7 v2.x code with the production mode (P, T, etc.)
  * :version           HL7 messaging versions being sent (i.e. 2.3)
  * :text-message      Textual message indicating acknowledgement"
  [acknowledgement-map]
  (core/mllp-hl7-ack-socket-handler acknowledgement-map))
