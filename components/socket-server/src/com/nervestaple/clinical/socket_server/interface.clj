(ns com.nervestaple.clinical.socket-server.interface
  (:require
   [com.nervestaple.clinical.socket-server.core :as core]))

(defn mllp-echo-socket-handler
  "Accepts the name of the connected client and the Socket created when the client
  connected. Attaches the socket to a handler that echoes back each MLLP message
  that is sent by the client.

  Optionally a `message-handler-fn` may be provided to perform additional
  processing with the incoming message. The function should accept one argument
  that accepts a map with the following keys:

  * :message   The message received from the client
  * :response  The response returned by the server"
  ([client-name socket]
   (core/mllp-echo-socket-handler client-name socket))
  ([client-name socket message-handler-fn]
   (core/mllp-echo-socket-handler client-name socket message-handler-fn)))

(defn echo-socket-handler
  "Accepts the name of the connected client and the Socket created when the client
  connected. Attaches the socket to a handler that echoes back each line of text
  that is sent by the client.

  Optionally a `message-handler-fn` may be provided to perform additional
  processing with the incoming message. The function should accept one argument
  that accepts a map with the following keys:

  * :message   The message received from the client
  * :response  The response returned by the server"
  ([client-name socket]
   (core/echo-socket-handler client-name socket))
  ([client-name socket message-handler-fn]
   (core/echo-socket-handler client-name socket message-handler-fn)))

(defn start-listener
  "Accepts a map with a listener configuration and a function that will handle the
  new Socket that's created when a client connects, returns an handle on the
  running server. A listener configuration should have the following keys:

  * :address  An IP address or host name to listen on
  * :port     The port to listen on

  The `socket-handler-fn` should accept two arguments: the name of the
  connection client (typically a string with a number) and the Socket created
  when the client connects. From there, this handling function can open the
  input and output streams from the socket and talk to the client.

  Optionally a `message-handler-fn` may be provided to perform additional
  processing with the incoming message. The function should accept one argument
  that accepts a map with the following keys:

  * :message   The message received from the client
  * :response  The response returned by the server"
  ([listener-config socket-handler-fn]
   (core/start-listener listener-config socket-handler-fn))
  ([listener-config socket-handler-fn message-hander-fn]
   (core/start-listener listener-config socket-handler-fn message-hander-fn)))

(defn stop-listener
  "Accepts a handle on a running server and closes that server."
  [server]
  (core/stop-listener server))
