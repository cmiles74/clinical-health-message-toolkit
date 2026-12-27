(ns com.nervestaple.clinical.hl7-socket.interface-test
  (:require
   [clojure.string :as string]
   [clojure.test :refer [deftest is testing]]
   [com.nervestaple.clinical.message-parser.interface :as parser]
   [com.nervestaple.clinical.hl7-socket.interface :as hl7-socket]
   [com.nervestaple.clinical.log.interface :as log]
   [com.nervestaple.clinical.mllp.interface :as mllp]
   [com.nervestaple.clinical.socket-server.interface :as socket-server])
  (:import
   [java.io BufferedReader InputStreamReader]
   [java.net Socket]
   [java.util Date]))

(defn test-message
  "Returns a test message with a unique message id."
  []
  (str "MSH|^~\\&|AcmeHIS|StJohn|CATH|StJohn|20061019172719||ORM^O01|"
       (. (new Date) getTime) "|P|2.3" (char parser/ASCII_CR)
       "PID|||20301||Durden^Tyler^^^Mr.||19700312|M|||88 Punchward Dr.^^Los Angeles^CA^11221^USA|||||||" (char parser/ASCII_CR)
       "PV1||O|OP^^||||4652^Paulson^Robert|||OP|||||||||9|||||||||||||||||||||||||20061019172717|20061019172718" (char parser/ASCII_CR)
       "ORC|NW|20061019172719" (char parser/ASCII_CR)
       "OBR|1|20061019172719||76770^Ultrasound: retroperitoneal^C4|||12349876" (char parser/ASCII_CR)
       "ZQRY|Y|Y|||||||||||||20230915|000072816|1907838|||||||||" (char parser/ASCII_CR)))

(defn test-message-no-time
  "Returns a test message with a unique message id."
  []
  (str "MSH|^~\\&|AcmeHIS|StJohn|CATH|StJohn|||ORM^O01|"
       (. (new Date) getTime) "|P|2.3" (char parser/ASCII_CR)
       "PID|||20301||Durden^Tyler^^^Mr.||19700312|M|||88 Punchward Dr.^^Los Angeles^CA^11221^USA|||||||" (char parser/ASCII_CR)
       "PV1||O|OP^^||||4652^Paulson^Robert|||OP|||||||||9|||||||||||||||||||||||||20061019172717|20061019172718" (char parser/ASCII_CR)
       "ORC|NW|20061019172719" (char parser/ASCII_CR)
       "OBR|1|20061019172719||76770^Ultrasound: retroperitoneal^C4|||12349876" (char parser/ASCII_CR)
       "ZQRY|Y|Y|||||||||||||20230915|000072816|1907838|||||||||" (char parser/ASCII_CR)))

(defn test-message-no-type
  "Returns a test message with a unique message id and no type."
  []
  (str "MSH|^~\\&|AcmeHIS|StJohn|CATH|StJohn|20061019172719|||"
       (. (new Date) getTime) "|P|2.3" (char parser/ASCII_CR)
       "PID|||20301||Durden^Tyler^^^Mr.||19700312|M|||88 Punchward Dr.^^Los Angeles^CA^11221^USA|||||||" (char parser/ASCII_CR)
       "PV1||O|OP^^||||4652^Paulson^Robert|||OP|||||||||9|||||||||||||||||||||||||20061019172717|20061019172718" (char parser/ASCII_CR)
       "ORC|NW|20061019172719" (char parser/ASCII_CR)
       "OBR|1|20061019172719||76770^Ultrasound: retroperitoneal^C4|||12349876" (char parser/ASCII_CR)
       "ZQRY|Y|Y|||||||||||||20230915|000072816|1907838|||||||||" (char parser/ASCII_CR)))

(defn test-message-no-id
  "Returns a test message without a unique message id."
  []
  (str "MSH|^~\\&|AcmeHIS|StJohn|CATH|StJohn|20061019172719||ORM^O01||P|2.3" (char parser/ASCII_CR)
       "PID|||20301||Durden^Tyler^^^Mr.||19700312|M|||88 Punchward Dr.^^Los Angeles^CA^11221^USA|||||||" (char parser/ASCII_CR)
       "PV1||O|OP^^||||4652^Paulson^Robert|||OP|||||||||9|||||||||||||||||||||||||20061019172717|20061019172718" (char parser/ASCII_CR)
       "ORC|NW|20061019172719" (char parser/ASCII_CR)
       "OBR|1|20061019172719||76770^Ultrasound: retroperitoneal^C4|||12349876" (char parser/ASCII_CR)
       "ZQRY|Y|Y|||||||||||||20230915|000072816|1907838|||||||||" (char parser/ASCII_CR)))

(deftest mllp-hl7-ack-listener-test
  (testing "Test the MLLP HL7 v2.x with Acknowledgement listener"
    (let [messages-out (atom [])
          messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9810}
                  (hl7-socket/mllp-hl7-ack-socket-handler
                   {:sending-app "TEST APPLICATION"
                    :sending-facility "TEST FACILITY"
                    :production-mode "T"
                    :version "2.3"
                    :text-message "Successfully received!"})
                  #(swap! messages-handled conj %))
          client-socket (Socket. "localhost" 9810)
          input-stream (BufferedReader.
                        (InputStreamReader. (.getInputStream client-socket)))
          output-stream (.getOutputStream client-socket)]
      (try

        ;; write our test HL7 message
        (mllp/write-stream output-stream (test-message))
        (Thread/sleep 100)

        ;; read in our HL7 ACK
        (let [buffer (char-array 142)]
          (.read input-stream buffer 0 142)
          (log/debug "<< Test client read: " (String. buffer))
          (swap! messages-out conj (string/trim (String. buffer))))

        (log/debug "<< Test client received:" @messages-out)
        (log/debug "-- Messages handled:" @messages-handled)
        (is (and (string/ends-with? (first @messages-out) "Successfully received!")
                 (< 0 (count @messages-handled))
                 (not (nil? (first @messages-handled)))))
        (catch Exception exception
          (log/warn (.getMessage exception)))
        (finally
          (.close client-socket)
          (socket-server/stop-listener server))))))

(deftest mllp-hl7-ack-listener-test-no-time
  (testing "Test the missing time error, MLLP HL7 v2.x with Acknowledgement listener"
    (let [messages-out (atom [])
          messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9811}
                  (hl7-socket/mllp-hl7-ack-socket-handler
                   {:sending-app "TEST APPLICATION"
                    :sending-facility "TEST FACILITY"
                    :production-mode "T"
                    :version "2.3"
                    :text-message "Successfully received!"})
                  #(swap! messages-handled conj %))
          client-socket (Socket. "localhost" 9811)
          input-stream (BufferedReader.
                        (InputStreamReader. (.getInputStream client-socket)))
          output-stream (.getOutputStream client-socket)]
      (try

        ;; write our test HL7 message
        (mllp/write-stream output-stream (test-message-no-time))
        (Thread/sleep 100)

        ;; read in our HL7 ACK
        (let [buffer (char-array 204)]
          (.read input-stream buffer 0 204)
          (log/debug "<< Test client read: " (String. buffer))
          (swap! messages-out conj (string/trim (String. buffer))))

        (log/debug "<< Test client received:" @messages-out)
        (log/debug "-- Messages handled:" @messages-handled)
        (is (and
             (string/includes? (first @messages-out) "MSA|AR")
             (string/includes? (first @messages-out) "ERR|")
             (string/ends-with? (first @messages-out)
                                "ERR|||101^No message time provided in MSH 7^HL70357|E")
             (< 0 (count @messages-handled))
             (not (nil? (first @messages-handled)))))
        (catch Exception exception
          (log/warn (.getMessage exception)))
        (finally
          (.close client-socket)
          (socket-server/stop-listener server))))))

(deftest mllp-hl7-ack-listener-test-no-type
  (testing "Test the missing message type error,  MLLP HL7 v2.x with Acknowledgement listener"
    (let [messages-out (atom [])
          messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9812}
                  (hl7-socket/mllp-hl7-ack-socket-handler
                   {:sending-app "TEST APPLICATION"
                    :sending-facility "TEST FACILITY"
                    :production-mode "T"
                    :version "2.3"
                    :text-message "Successfully received!"})
                  #(swap! messages-handled conj %))
          client-socket (Socket. "localhost" 9812)
          input-stream (BufferedReader.
                        (InputStreamReader. (.getInputStream client-socket)))
          output-stream (.getOutputStream client-socket)]
      (try

        ;; write our test HL7 message
        (mllp/write-stream output-stream (test-message-no-type))
        (Thread/sleep 100)

        ;; read in our HL7 ACK
        (let [buffer (char-array 204)]
          (.read input-stream buffer 0 204)
          (log/debug "<< Test client read: " (String. buffer))
          (swap! messages-out conj (string/trim (String. buffer))))

        (log/debug "<< Test client received:" @messages-out)
        (log/debug "-- Messages handled:" @messages-handled)
        (is (and
             (string/includes? (first @messages-out) "MSA|AR")
             (string/includes? (first @messages-out) "ERR|")
             (string/ends-with? (first @messages-out)
                                "ERR|||101^No message type provided in MSH 9^HL70357|E")
             (< 0 (count @messages-handled))
             (not (nil? (first @messages-handled)))))
        (catch Exception exception
          (log/warn (.getMessage exception)))
        (finally
          (.close client-socket)
          (socket-server/stop-listener server))))))

(deftest mllp-hl7-ack-listener-test-no-id
  (testing "Test the missing message id error,  MLLP HL7 v2.x with Acknowledgement listener"
    (let [messages-out (atom [])
          messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9813}
                  (hl7-socket/mllp-hl7-ack-socket-handler
                   {:sending-app "TEST APPLICATION"
                    :sending-facility "TEST FACILITY"
                    :production-mode "T"
                    :version "2.3"
                    :text-message "Successfully received!"})
                  #(swap! messages-handled conj %))
          client-socket (Socket. "localhost" 9813)
          input-stream (BufferedReader.
                        (InputStreamReader. (.getInputStream client-socket)))
          output-stream (.getOutputStream client-socket)]
      (try

        ;; write our test HL7 message
        (mllp/write-stream output-stream (test-message-no-id))
        (Thread/sleep 100)

        ;; read in our HL7 ACK
        (let [buffer (char-array 192)]
          (.read input-stream buffer 0 192)
          (log/debug "<< Test client read: " (String. buffer))
          (swap! messages-out conj (string/trim (String. buffer))))

        (log/debug "<< Test client received:" @messages-out)
        (log/debug "-- Messages handled:" @messages-handled)
        (is (and
             (string/includes? (first @messages-out) "MSA|AR")
             (string/includes? (first @messages-out) "ERR|")
             (string/ends-with? (first @messages-out)
                                "ERR|||101^No message control ID provided in MSH 10^HL70357|E")
             (< 0 (count @messages-handled))
             (not (nil? (first @messages-handled)))))
        (catch Exception exception
          (log/warn (.getMessage exception)))
        (finally
          (.close client-socket)
          (socket-server/stop-listener server))))))
