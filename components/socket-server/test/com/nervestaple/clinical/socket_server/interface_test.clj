(ns com.nervestaple.clinical.socket-server.interface-test
  (:require
   [clojure.string :as string]
   [clojure.test :refer [deftest is testing]]
   [com.nervestaple.clinical.log.interface :as log]
   [com.nervestaple.clinical.socket-server.interface :as socket-server])
  (:import
   [java.io BufferedReader InputStreamReader]
   [java.net Socket SocketException]
   [java.time LocalTime]))

(defn read-chars
  "Accepts an input stream and a number of characters to read. Blocks until the
  specified numbers of characters are read or the provided timeout (in seconds)
  has elapsed. Returns a string with the characters read."
  [input-stream timeout-seconds num-chars]
  (let [expiry (.plusSeconds (LocalTime/now) timeout-seconds)]
    (loop [char-in (.read input-stream) chars-read []]
      (if (or (not= num-chars (count chars-read))
              (.isAfter (LocalTime/now) expiry))
        (recur (.read input-stream) (conj chars-read (char char-in)))
        (string/trim (apply str chars-read))))))

(deftest echo-listener-test
  (testing "Test the echo listener"
    (let [messages-out (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9808}
                  socket-server/echo-socket-handler)
          client-socket (Socket. "localhost" 9808)
          input-stream (BufferedReader.
                        (InputStreamReader. (.getInputStream client-socket)))
          output-stream (.getOutputStream client-socket)]
      (try

        (.write output-stream (.getBytes "test 1\n"))
        (.flush output-stream)
        (swap! messages-out conj (.readLine input-stream))

        (.write output-stream (.getBytes "test 2\n"))
        (.flush output-stream)
        (swap! messages-out conj (.readLine input-stream))

        (.close client-socket)
        (log/debug "Test client received:" @messages-out)
        (is (and (= "6, test 1" (first @messages-out))
                 (= "6, test 2" (second @messages-out))))
        (catch SocketException exception
          (log/warn (.getmessage exception)))
        (finally
          (.close client-socket)
          (socket-server/stop-listener server))))))

(deftest echo-listener-test-with-message-handler
  (testing "Test the echo listener with message handling"
    (let [messages-out (atom [])
          messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9809}
                  socket-server/echo-socket-handler
                  #(swap! messages-handled conj %))
          client-socket (Socket. "localhost" 9809)
          input-stream (BufferedReader.
                        (InputStreamReader. (.getInputStream client-socket)))
          output-stream (.getOutputStream client-socket)]
      (try

        (.write output-stream (.getBytes "test 1\n"))
        (.flush output-stream)
        (swap! messages-out conj (.readLine input-stream))
        (Thread/sleep 250)
        (.write output-stream (.getBytes "test 2\n"))
        (.flush output-stream)
        (swap! messages-out conj (.readLine input-stream))

        (.close client-socket)
        (log/debug "Test client received:" @messages-out)
        (log/debug "Test server handled messages:" @messages-handled)
        (is (and (= "6, test 1" (first @messages-out))
                 (= "6, test 2" (second @messages-out))
                 (= "test 1" (:message (first @messages-handled)))
                 (= "test 2" (:message (second @messages-handled)))))
        (catch SocketException exception
          (log/warn (.getmessage exception)))
        (finally
          (.close client-socket)
          (socket-server/stop-listener server))))))

(deftest mllp-echo-listener-test
  (testing "Test the MLLP echo listener"
    (let [messages-out (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9810}
                  socket-server/mllp-echo-socket-handler)
          client-socket (Socket. "localhost" 9810)
          input-stream (BufferedReader.
                        (InputStreamReader. (.getInputStream client-socket)))
          output-stream (.getOutputStream client-socket)]
      (try

        (.write output-stream (.getBytes "test 1\r"))
        (.flush output-stream)
        (swap! messages-out conj (string/trim (read-chars input-stream 2 8)))

        (.write output-stream (.getBytes "test 2\r"))
        (.flush output-stream)
        (swap! messages-out conj (string/trim (read-chars input-stream 2 8)))

        (log/debug "Test client received:" @messages-out)
        (is (and (= "test 1" (first @messages-out))
                 (= "test 2" (second @messages-out))))
        (catch SocketException exception
          (log/warn (.getMessage exception)))
        (finally
          (.close client-socket)
          (socket-server/stop-listener server))))))

(deftest mllp-echo-listener-test-with-message-handler
  (testing "Test the MLLP echo listener"
    (let [messages-out (atom [])
          messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9811}
                  socket-server/mllp-echo-socket-handler
                  #(swap! messages-handled conj %))
          client-socket (Socket. "localhost" 9811)
          input-stream (BufferedReader.
                        (InputStreamReader. (.getInputStream client-socket)))
          output-stream (.getOutputStream client-socket)]
      (try

        (.write output-stream (.getBytes "test 1\r"))
        (.flush output-stream)
        (swap! messages-out conj (string/trim (read-chars input-stream 2 8)))
        (Thread/sleep 250)
        (.write output-stream (.getBytes "test 2\r"))
        (.flush output-stream)
        (swap! messages-out conj (string/trim (read-chars input-stream 2 8)))

        (log/debug "Test client received:" @messages-out)
        (log/debug "Test server handled:" @messages-handled)
        (is (and (= "test 1" (first @messages-out))
                 (= "test 2" (second @messages-out))
                 (= "test 1" (:message (first @messages-handled)))
                 (= "test 2" (:message (second @messages-handled)))))
        (catch SocketException exception
          (log/warn (.getMessage exception)))
        (finally
          (.close client-socket)
          (socket-server/stop-listener server))))))
