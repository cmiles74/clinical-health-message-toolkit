(ns com.nervestaple.clinical.hl7-client.interface
  (:require
   [com.nervestaple.clinical.hl7-client.core :as core]
   [com.nervestaple.clinical.hl7-client.persistent :as persistent]))

(defn create-persistent-client
  "Accepts a TCP server host name and port, the number of milliseconds to pause
  before attempting to re-connect, a atom for holding the client socket and an
  atom used to indicate if re-connection attempts to the server should be
  attempted. Opens a connection to the server in a separate thread and attempts
  to reconnect if there is a network failure. Returns a function that may be
  called to close the client and re-attempt a connection (typically used if a
  failure occurs)."
  [tcp-server tcp-port reconnect-ms socket-atom control-atom]
  (persistent/create-client tcp-server tcp-port reconnect-ms socket-atom
                            control-atom))

(defn write-client
  "Accepts a client socket and a message, writes the provided message in an MLLP
  envelope to the client socket's output stream, then reads and returns the
  response. This function will throw an exception if there's any problems
  writing the message to the client.

  Typically you would want to use this function in tandem with a persistent
  client connection. If any exceptions are thrown, you can then reset the
  connection and (possibly) try again."
  [client-socket message]
  (core/write-client client-socket message))

(defn send-message
  "Accepts a host name of a TCP server, a port and a message to send. Opens the
  port on the server and writes the message wrapped in an MLLP envelope and then
  reads and returns the response. The connection is then closed and the response
  returned. This function will throw an exception if there's any problem writing
  the message to the client."
  [tcp-server tcp-port message]
  (core/send-message tcp-server tcp-port message))

(defn handle-hl7-send
  "Accepts a map of handler data and returns a message handler function that will
  accept a message that includes HL7v2 data and then send that HL7v2
  data (wrapped in an MLLP envelope) to a TCP server on the specified port. The
  following keys may be provided on the handler map:

  * `:tcp-server` The server to which the message will be written
  * `:tcp-port` Port on the server for writing the ex-message
  * `:hl7-key` Key on message with the HL7v2 data, defaults to `:message`

  The response from the server will be stored on the `:hl7-client-response` key
  of the message, any exceptions that occur will be stored on the
  `:hl7-client-error` key of the message. "
  [handler]
  (core/handle-hl7-send handler))

(defn handle-persistent-hl7-send
  "Accepts a map of handler data and returns a message handler function that will
  accept a message that includes HL7v2 data and then send that HL7v2
  data (wrapped in an MLLP envelope) to a TCP server on the specified port. The
  client connection to the server will be held open and if it is closed or if an
  exception occurs, the connection will be re-opened after a short delay. The
  following keys may be provided on the handler map:

  * `:tcp-server` The server to which the message will be written
  * `:tcp-port` Port on the server for writing the ex-message
  * `:reconnect-delay` Time to delay (in ms) before re-connecting, default 1s
  * `:hl7-key` Key on message with the HL7v2 data, defaults to `:message`

  The response from the server will be stored on the `:hl7-client-response` key
  of the message, any exceptions that occur will be stored on the
  `:hl7-client-error` key of the message.

  A function may also be passed that will be called after the persistent client
  is created. It should accept three arguments: the atom with the client socket,
  the atom with the control flag and a function that will reset the client
  connection."
  ([handler]
   (core/handle-persistent-hl7-send handler))
  ([handler create-handler]
   (core/handle-persistent-hl7-send handler create-handler)))

(defn close-client
  "Accepts an atom with a client socket and an atom with a control flag. Closes
  linked persistent client connection."
  [socket-atom control-atom]
  (core/close-client socket-atom control-atom))
