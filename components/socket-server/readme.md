# Socket Server

Provides a component that makes it a little easier to create a server socket and to talk to clients. You supply a map with the listener configuration and a function to handle the client's socket (and, optionally, a function for handling received messages) and this code will handle creating the socket and spinning up a new thread each time a client connects.

## Creating a Server Socket

Creating a new server socket and listening for connections is easy!

```clojure
(ns awesome.project
  (:require [com.nervestaple.clinical.socket-server.interface :as server]))

(defn start-server []
  (server/start-listener
    {:address "localhost" :port 9090}

    ;; handle client connection and read a message
    (fn [client socket]
      (let [input-stream (.getInputStream socket)
            output-stream (.getOutputStream socket)]
        ... do cool stuff here...
        (.close socket))

    ;; called after message is sent for further processing
    (fn [msg-resp]
      (log/debug "Received message:" (:message msg-resp)
      (log/debug "Sent message:" (:response msg-resp)))))))
```

The idea here is that we want to separate the reading and the acknowledgement of that message from any additional processing (writing to disk, submitting to a database, etc.)

We also have a canned listener that you may model on, it reads a line of data from the client and then echos it back. Note that even though a message handler function isn't used here, we could if we wanted.

```clojure
(defn start-server []
  (server/start-listener
    {:address "localhost" :port 9090}
    server/echo-socket-handler))
```
