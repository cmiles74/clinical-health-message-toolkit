# Clinical Health Messaging Client

This component provides a client that may be used to communicate with an HL7
v2.x messaging interface over TCP. It will take care of wrapping the message in
a Minimum Low Level Protocol (MLLP) envelop as well as reading the response from
the messaging server.

To open a connection to an HL7 v2 messaging server and write an MLLP wrapped HL7v2 message...

```clojure
(ns awesome.project
  (:require
    [com.nervestaple.clinical.hl7-client.interface :as client]))

(defn send-message
  [hl7-message]
  (let [response (client/send-message "someone.somewhere.com" 555 message)]
    (println (str "Response: " response))))
```

Often you may find that you need to send a series of messages. In that case you can provide a map defining the server to which you are sending messages and use that to create a function that will accept a message and then send it over to that server.

```clojure
(def handler
  (client/handle-hl7-send {:tcp-server "interface.stfrancis.org"
                           :tcp-port 2575}))

(def response
  (handler {:message "MSH|^~\\&|NRVSTPL^1.3.6.1.4.1.27248.1.17^ISO|Saint..."}))

(if (response :hl7-client-error)
  (println (str "Oops! " (response :hl7-client-error)))
  (println (response :hl7-client-response)))
```

Now we can pass any number of messages to the same server, we can pass them to `handler` and it will take care of the rest. `;-)` Each time a message is passed, it will open a connection to the server, send the message, read the response and then close the connection.

We provide a "persistent" variant that will connect to the server and then hold that connection open. When the connection is closed it will wait a specified delay (1s) and then attempt to re-open the connection and continue to retry until a new connection is opened. When you send a message the connection is already open.

```clojure
(def client-info (atom nil))

(def handler
  (client/handle-persistent-hl7-send {:tcp-server "interface.stfrancis.org"
                                      :tcp-port 2575}
                                     (fn [socket control reset]
                                       (reset! client-info
                                               {:socket socket
                                                :control control
                                                :reset reset}))))
```

In this case we define an atom to hold the data about our persistent connection, then we pass a function into the `handler-persistent-hl7-send` function that stores this information. Now we have the ability to close this connection when we are done with it.

```clojure
(hl7-close-client (:socket @client-info) (:control @client-info))
```
