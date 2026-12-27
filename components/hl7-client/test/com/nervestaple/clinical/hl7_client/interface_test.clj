(ns com.nervestaple.clinical.hl7-client.interface-test
  (:require
   [clojure.string :as string]
   [clojure.test :refer [deftest is testing]]
   [com.nervestaple.clinical.hl7-client.interface :as hl7-client]
   [com.nervestaple.clinical.socket-server.interface :as socket-server]
   [com.nervestaple.clinical.hl7-socket.interface :as hl7-socket]
   [com.nervestaple.clinical.log.interface :as log])
  (:import
   [java.net Socket]))

(def HL7-MESSAGE
  (str
   "MSH|^~\\&|CPSI^1.3.6.1.4.1.27248.1.17^ISO|Saint Francis Hospital^X.XX.XXX.X.XXXXXX.X.XX.X.X^ISO|Receiving Application^X.XX.XXX.X.XXXXXX.X.XX.X.X^ISO|Receiving Facility^X.XX.XXX.X.XXXXXX.X.XX.X.X^ISO|19991008082807-0500||ADT^A01^ADT_A01|1999100808280707|P|2.5.1||\r"
   "SFT|CPSI|21|CPSI|2101.06||20220728\r"
   "EVN|A01|1999100808280693|19991006000000|03|h02038b|1999100808280693|Saint Francis Hospital^1.3.6.1.4.1.27248.2.1273.1^ISO\r"
   "PID|1||42108^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^MR^Saint Francis Hospital&Facility OID&ISO~777490^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^VN^Saint Francis Hospital&Facility OID&ISO~00009860^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^PN^Saint Francis Hospital&Facility OID&ISO~429923847^^^HL7&2.16.840.1.113883.4.1&ISO^SS^Saint Francis Hospital&Facility OID&ISO|3044|DURDEN&&&NA^TLER^K^^^^L|^^^^^^U|19501101^YYYYMMDD|M||W^White^CPSI|49 BANCROFT MILLS RD^^WILMINGTON^DE^19806^USA^M^^003|003|2125550229^PRN^PH^^1^212^5550229~2125558115^ORN^CP^^1^212^5558115||English^^HL70296|M^^HL70002|^^HL70006|777490^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^AN^Saint Francis Hospital&Facility OID&ISO|429923847^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^SS^Saint Francis Hospital&Facility OID&ISO|||N^Not Hispanic or Latino^HL70189|^NA|||||B||N\r"
   "PD1|U|||003399^QUINCY^WILLIAM^Y||||||||Y|19991006000000||N|U\r"
   "NK1|1|SINGER^MARLA^N^^^^L|SPO|49 BANCROFT MILLS RD^^WILMINGTON^DE^19806^USA|^PRN^PH^^1^212^5558823|^WPN^PH^^1^212^5552021|C^Emergency Contact^HL70131||||||||||||||||||||||Spouse\r"
   "NK1|2|PAULSON^ROBERT^L|BRO|49 BANCROFT MILLS RD^^WILMINGTON^DE^19806^USA|||O^Other^HL70131||||||||||||||||||||||Brother\r"
   "NK1|3||EMR|^^^^^USA|||E^Other^HL70131||||||RETIRED||||||||||||||||Employer\r"
   "PV1|1|O^O/P^00|120^103^^Saint Francis Hospital&Facility OID&ISO|N|||192999^MCCOY^LEONARD^H^^DR^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^L^^^FI^Saint Francis Hospital&Facility OID&ISO~1336675123^^^^^^^^National Provider ID&2.16.840.1.113883.4.6&ISO^^^^NPI~FO8245056^^^^^^^^Drug Enforcement Agency&2.16.840.1.113883.11.19254&ISO^^^^DEA|877817^CRUSHER^BEVERLY^J^^DR^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^L^^^FI^Saint Francis Hospital&Facility OID&ISO~1619129616^^^^^^^^National Provider ID&2.16.840.1.113883.4.6&ISO^^^^NPI|877817^CRUSHER^BEVERLY^J^^DR^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^L^^^FI^Saint Francis Hospital&Facility OID&ISO~1619129616^^^^^^^^National Provider ID&2.16.840.1.113883.4.6&ISO^^^^NPI|OB^OBSERVATION|^^^^^^^^|||13|||192999^MCCOY^LEONARD^H^^DR^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^L^^^FI^Saint Francis Hospital&Facility OID&ISO~1336675123^^^^^^^^National Provider ID&2.16.840.1.113883.4.6&ISO^^^^NPI~FO8245056^^^^^^^^DEA&DEA OID&ISO^^^^DEA|2^O/P^00|777490^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^AN^Saint Francis Hospital&Facility OID&ISO|EBN|||||||||N|||||||^||REGULAR||||||19991006204300||     7967.54|     7967.54|         .00|0|00009860^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^PN^Saint Francis Hospital&Facility OID&ISO|V\r"
   "PV2||OB|IP- HYPOGLYCEMIA||||U|19991006000000||||||||||||||N|||||||||||||||N||||||U|||N\r"
   "OBX|1|ST|1010.3^Height||066|Inches\r"
   "OBX|2|ST|1010.1^Body Weight||170.80|pounds\r"
   "AL1|1|DA|00000020^PCN (penicillin)^MICROMEDEX|U^UNKNOWN|\r"
   "GT1|1||DURDEN^TYLER^K||49 BANCROFT MILLS RD^^WILMINGTON^DE^19806^1|2125550229^PRN^PH^^1^212^5550229~2125558115^ORN^CP^DECLINED 11-10-21^1^870^8458115||19501101|F|||9996731287|||1|RETIRED|^^^^^1||||||||||||RET||||||||||||||||||||||RETIRED\r"
   "IN1|1|MC^^CPSI|EBN|WELLCARE  MCARE HMO O/P^L^^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^NII^Saint Francis Hospital&Facility OID&ISO^A^EBN|PO BOX 4438^^SCRANTON^PA^185050000^USA^L^^||8662352770^ASN^PH^^1^866^2352770||.^L^^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^NII^Saint Francis Hospital&Facility OID&ISO^L^.|^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^EI^Saint Francis Hospital&Facility OID&ISO^|RETIRED^L^^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^EI^Saint Francis Hospital&Facility OID&ISO^L^|||^^|MC|DURDEN^TYLER^K^^^^L|18^^CPSI|19501101|49 BANCROFT MILLS RD^^WILMINGTON^DE^19805||||||||||19991008|||||||20053206|     .00||000|     .00|||F|\r"
   "IN2||1|||||||||||||||||||     .00\r"
   "ACC|199910061700|ER TO IP^^CPSI|11|^^CPSI||||ER TO IP\r"
   "UB1|1|||||000||000|000|||^^CPSI^^CPSI|||\r"
   "UB2|1|000||000|000\r"
   "ZEI|1|RET|RETIRED|^^^^|\r"
   "ZRV|Y^20220806|Y^20220806000000|^\r"
   "ZED|1|19991006173500|N|19991006204300|W|7|901775^CHAPEL^CHRISTINE^N^^^^^CPSI&1.3.6.1.4.1.27248.2.1427.1&ISO^^^^PRN^Saint Francis Hospital|AM|IP- HYPOGLYCEMIA|3|7|URGENT\r"))

(deftest write-client-test
  (testing "Writes a message to a client socket"
    (let [messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9818}
                  (hl7-socket/mllp-hl7-ack-socket-handler
                   {:sending-app "TEST APPLICATION"
                    :sending-facility "TEST FACILITY"
                    :production-mode "T"
                    :version "2.3"
                    :text-message "Successfully received!"})
                  #(swap! messages-handled conj %))]
      (try
        (let [client-socket (Socket. "localhost" 9818)
              response (hl7-client/write-client client-socket HL7-MESSAGE)]
          (log/debug "Sent:" HL7-MESSAGE)
          (log/debug "Received:" response)
          (log/debug "Test Server Received:" @messages-handled)

          ;; wait for message to be sent and response received
          (loop [attempts 0]
            (when-not (and (> 10 attempts) (< 0 (count @messages-handled)))
              (Thread/sleep 250)
              (recur (inc attempts))))

          (is response)
          (is (< 0 (count @messages-handled)))
          (is (string/ends-with? (-> @messages-handled first :message) "\r"))
          (is (string/starts-with?
               response
               "MSH|^~\\&|TEST APPLICATION|TEST FACILITY|CPSI^1.3.6.1.4.1.27248.1.17^ISO|Saint Francis Hospital^X.XX.XXX.X.XXXXXX.X.XX.X.X^ISO|"))
          (is (string/ends-with?
               response
               "|ACK|1999100808280707|T|2.3\rMSA|AA|1999100808280707|Successfully received!\r")))
        (catch Exception exception
          (log/warn exception))
        (finally
          (socket-server/stop-listener server))))))

(deftest send-message-test-persistent
  (testing "Sends messages to a persistent client socket"
    (let [messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9819}
                  (hl7-socket/mllp-hl7-ack-socket-handler
                   {:sending-app "TEST APPLICATION"
                    :sending-facility "TEST FACILITY"
                    :production-mode "T"
                    :version "2.3"
                    :text-message "Successfully received!"})
                  #(swap! messages-handled conj %))
          socket-atom (atom nil)
          control-atom (atom true)
          reset-fn (hl7-client/create-persistent-client
                    "localhost" 9819 250 socket-atom control-atom)]
      (try

        ;; wait for the client connection to open
        (while (nil? @socket-atom) (Thread/sleep 50))
        (let [response-1 (hl7-client/write-client @socket-atom HL7-MESSAGE)
              response-2 (hl7-client/write-client @socket-atom HL7-MESSAGE)]

          ;; reset client connection, wait to reopen
          (reset-fn)

          (log/debug "Test Server Received:" @messages-handled)
          (while (nil? @socket-atom) (Thread/sleep 50))
          (log/debug "Response 1:" response-1)
          (log/debug "Response 2:" response-2)

          (is (= 2 (count @messages-handled)))
          (is (string/starts-with?
               response-1
               "MSH|^~\\&|TEST APPLICATION|TEST FACILITY|CPSI^1.3.6.1.4.1.27248.1.17^ISO|Saint Francis Hospital^X.XX.XXX.X.XXXXXX.X.XX.X.X^ISO|"))
          (is (string/ends-with?
               response-1
               "|ACK|1999100808280707|T|2.3\rMSA|AA|1999100808280707|Successfully received!\r"))
          (is (string/starts-with?
               response-2
               "MSH|^~\\&|TEST APPLICATION|TEST FACILITY|CPSI^1.3.6.1.4.1.27248.1.17^ISO|Saint Francis Hospital^X.XX.XXX.X.XXXXXX.X.XX.X.X^ISO|"))
          (is (string/ends-with?
               response-2
               "|ACK|1999100808280707|T|2.3\rMSA|AA|1999100808280707|Successfully received!\r"))
          (is (not (nil? reset-fn))))
        (finally
          (hl7-client/close-client socket-atom control-atom)
          (socket-server/stop-listener server))))))

(deftest handle-hl7-send-test
  (testing "Sends a message to a client socket"
    (let [messages-handled (atom [])
          server (socket-server/start-listener
                  {:address "localhost" :port 9820}
                  (hl7-socket/mllp-hl7-ack-socket-handler
                   {:sending-app "TEST APPLICATION"
                    :sending-facility "TEST FACILITY"
                    :production-mode "T"
                    :version "2.3"
                    :text-message "Successfully received!"})
                  #(swap! messages-handled conj %))
          client-info (atom nil)
          handler (hl7-client/handle-persistent-hl7-send
                   {:tcp-server "localhost" :tcp-port 9820}
                   (fn [socket control reset]
                     (reset! client-info
                             {:socket socket :control control
                              :reset reset})))]
      (try

        ;; wait for the client connection to open
        (while (or (nil? @client-info)
                   (nil? (deref (:socket @client-info))))
          (Thread/sleep 50))

        (let [response-1 (handler {:message HL7-MESSAGE})
              response-2 (handler {:message HL7-MESSAGE})]
          (log/debug "Response 1:" response-1)
          (log/debug "Response 2:" response-2)
          (log/debug "Test Server Received:" @messages-handled)

          ;; wait for message to be sent and response received
          (Thread/sleep 500)

          (is response-1)
          (is response-2)
          (is (= 2 (count @messages-handled)))
          (is (string/starts-with?
               (:hl7-client-response response-1)
               "MSH|^~\\&|TEST APPLICATION|TEST FACILITY|CPSI^1.3.6.1.4.1.27248.1.17^ISO|Saint Francis Hospital^X.XX.XXX.X.XXXXXX.X.XX.X.X^ISO|"))
          (is (string/ends-with?
               (:hl7-client-response response-1)
               "|ACK|1999100808280707|T|2.3\rMSA|AA|1999100808280707|Successfully received!\r"))
          (is (string/starts-with?
               (:hl7-client-response response-2)
               "MSH|^~\\&|TEST APPLICATION|TEST FACILITY|CPSI^1.3.6.1.4.1.27248.1.17^ISO|Saint Francis Hospital^X.XX.XXX.X.XXXXXX.X.XX.X.X^ISO|"))
          (is (string/ends-with?
               (:hl7-client-response response-2)
               "|ACK|1999100808280707|T|2.3\rMSA|AA|1999100808280707|Successfully received!\r")))
        (catch Exception exception
          (log/warn exception))
        (finally
          (hl7-client/close-client (:socket @client-info) (:control @client-info))
          (socket-server/stop-listener server))))))
