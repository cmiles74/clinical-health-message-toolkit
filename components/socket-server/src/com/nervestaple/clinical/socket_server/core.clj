(ns com.nervestaple.clinical.socket-server.core
  (:require
   [com.nervestaple.clinical.log.interface :as log]
   [com.nervestaple.clinical.mllp.interface :as mllp])
  (:import
   [java.io BufferedReader InputStreamReader]
   [java.net InetAddress ServerSocket SocketException]))

(defn mllp-echo-socket-handler
  ([client-name socket]
   (mllp-echo-socket-handler client-name socket nil))
  ([client-name socket message-handler-fn]
   (try
     (let [input-stream (.getInputStream socket)
           output-stream (.getOutputStream socket)]
       (log/info (str "Handling connection for client " client-name))
       (mllp/read-stream input-stream
                         #(do (log/debug (str "-> " client-name ": " %))
                              (log/debug (str "<- " client-name ": " %))
                              (mllp/write-stream output-stream %)
                              (when message-handler-fn
                                (message-handler-fn {:message %
                                                     :response %})))))
     (catch Exception exception
       (log/warn (str "!! Client " client-name " : Unexpected exception - "
                      (.getMessage exception))
                 exception)))))

(defn echo-socket-handler
  ([client-name socket]
   (echo-socket-handler client-name socket nil))
  ([client-name socket message-handler-fn]
   (try
     (let [input-stream (BufferedReader.
                         (InputStreamReader. (.getInputStream socket)))
           output-stream (.getOutputStream socket)]
       (log/info (str "Handling connection for client " client-name))
       (loop [message-in (.readLine input-stream)]
         (let [message-out (str (count message-in) ", " message-in)]
           (log/debug (str "-> " client-name ": " message-in))
           (log/debug (str "<- " client-name ": " message-out))
           (.write output-stream (.getBytes (str message-out "\n")))
           (.flush output-stream)
           (when message-handler-fn
             (message-handler-fn {:message message-in
                                  :response message-out})))
         (when message-in
           (recur (.readLine input-stream)))))
     (catch Exception exception
       (log/warn (str "!! Client " client-name " : Unexpected exception - "
                      (.getMessage exception))
                 exception)))))

(defn start-listener
  ([listener-config socket-handler-fn]
   (start-listener listener-config socket-handler-fn nil))
  ([listener-config socket-handler-fn message-handler-fn]
   (log/info (str "👂 Listening for incoming clients on "
                  (:address listener-config) ":" (:port listener-config)))
   (try
     (let [address (InetAddress/getByName (:address listener-config))
           server-socket (ServerSocket. (:port listener-config) 0 address)]

      ;; start a thread for the server
       (future
         (loop []
           (try

             ;; listen for another connection
             (let [socket (.accept server-socket)
                   client-address (.getRemoteSocketAddress socket)]

               ;; start a thread to handle this client
               (future
                 (log/debug (str "Connection opened for client from "
                                 client-address " to "
                                 (:address listener-config) ":"
                                 (:port listener-config)))

                 ;; hand the socket to our handler code
                 (socket-handler-fn client-address socket
                                    #(future (message-handler-fn %)))

                 ;; the client has disconnected
                 (log/debug (str "Disconnect from client " client-address))
                 (.close socket)))
             (catch SocketException exception
               (log/debug (str "Unexpected connection error from client to "
                               (:address listener-config) ":"
                               (:port listener-config))
                          exception)))

           ;; loop to listen for the next client until the server closes
           (when (not (.isClosed server-socket))
             (recur))))

       ;; return the server socket to our caller
       server-socket)
     (catch Exception exception
       (log/warn (str "Unexpected exception while listening on "
                      (:address listener-config) ":" (:port listener-config))
                 exception)))))

(defn stop-listener
  [server]
  (when server
    (.close server)))




