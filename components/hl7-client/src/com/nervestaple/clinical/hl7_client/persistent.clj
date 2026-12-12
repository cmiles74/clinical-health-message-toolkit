(ns com.nervestaple.clinical.hl7-client.persistent
  (:require
   [com.nervestaple.clinical.log.interface :as log])
  (:import
   [java.io IOException EOFException]
   [java.net Socket SocketException]))

(defn create-client
  [tcp-server tcp-port reconnect-ms socket-atom control-atom]
  (let [;; function used to close and re-open connection
        reset-fn #(do
                    (log/debug (str "Closing connection to TCP server at "
                                    tcp-server " on port " tcp-port))
                    (reset! socket-atom nil))]

    ;; loop repeatedly in another thread to open the socket when closed
    (future
      (while @control-atom
        (try
          (when (nil? @socket-atom)
            (log/info (str "Connecting to TCP server at " tcp-server " on port " tcp-port))
            (let [socket (Socket. tcp-server tcp-port)]
              (.setKeepAlive socket true)
              (reset! socket-atom socket)))

          ;; reconnect on server or network connection errors
          (catch IOException _
            (log/warn "Exception writing data to server")
            (reset-fn))
          (catch EOFException _
            (log/warn "Exception reading data from server")
            (reset-fn))
          (catch SocketException _
            (log/warn "Exception opening connection to the server")
            (reset-fn)))

        ;; pause before next loop
        (Thread/sleep reconnect-ms)))

    ;; return function to close connection
    reset-fn))
