# Clinical Health Messaging Socket Handler

This component provides a server socket with a client socket handler that will read incoming clinical messages (HL7 v2.x) and, if required, reply to those messages with a valid acknowledgement message. From there, you may provide a function that does something with the message.

```clojure
(ns awesome.project
  (:require
    [com.nervestaple.clinical.socket-server.interface :as server]
    [com.nervestaple.clinical.hl7-socket.interface :as hl7-socket]))

(defn incoming-hl7-message
  [text]
  (println (str "Message received! " text)))

(defn my-hl7-server
  []
  (let [acknowledgement {:sending-app "TEST APPLICATION"
                         :sending-facility "TEST FACILITY"
                         :production-mode "T"
                         :version "2.3"
                         :text-message "Successfully received!"}]
    (socket/server {:address "localhost" :port 9091}
      (hl7-socket/mllp-hl7-ack-socket-handler acknowledgement
                                              incoming-hl7-message)))
```

The code above will listen on port 9090 for incoming messages in the Minimum Low Level Protocol (MLLP) format that contain clinical messages. It will unwrap and parse each message and send an acknowledgement to the client (using data from the provided map). It will then pass the textual message to our handling function, `incoming-hl7-message`. In this example we simply print the message to the console but we could do anything: write it to disk, insert it into a database table, add it to a queue, etc.

We also provide a similar function that doesn't write an acknowledgement message back to the client, `mllp-hl7-socket-handler`. It simply accepts the message and passes it to your handling function.

