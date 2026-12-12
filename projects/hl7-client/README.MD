# Clinical Message (HL7 v2) Client

This project provides functions for connecting to HL7 v2 Messaging servers and sending messages wrapped in [Minimum Low Level Protocol (MLLP)][mllp].

[![Clojars Project](https://img.shields.io/clojars/v/org.clojars.cmiles74/hl7-client.svg)](https://clojars.org/org.clojars.cmiles74/hl7-client)

[![cljdoc badge](https://cljdoc.org/badge/org.clojars.cmiles74/hl7-client)](https://cljdoc.org/d/org.clojars.cmiles74/hl7-client)

## Usage

First add the dependency to your project. If you are using Clojure `tools.deps`, you'll add something like the line below to your `deps.clj.` file. Remember to check the badge above or the Clojars website for the newest stable version.

    org.clojars.cmiles74/hl7-client {:mvn/version "1.2"}

You can now open a REPL for your project and import the `interface` namespace, that's where most of the good stuff lives.

```clojure
user> (require '[com.nervestaple.clinical.hl7-cient.interface :as client])
nil
```

Now you can create a function that will accept an HL7 v2 message and then send it to a server.

```clojure
(defn send-message
  [hl7-message]
  (let [response (client/send-message "someone.somewhere.com" 555 message)]
    (println (str "Response: " response))))

(send-message {:message "MSH|^~\\&|NRVSTPL^1.3.6.1.4.1.27248.1.17^ISO|..."})
```

More detailed information may be found in the component package.

## Building

To build the library jar file for this project, navigate to the root directory of the project and invoke the build script like so...

    cd ../..
    clj -T:build jar :project hl7-client

You will find the library in the target directory.

----
[mllp]: https://www.hl7.org/documentcenter/public/wg/inm/mllp_transport_specification.PDF
