# Research for issue 27: session ids

`probe.clj` checks which characters a keyword can hold (EDN and transit), and which pairs of different idents get the same session id. It loads `com.fulcrologic.rad.statechart.session` from the classpath, so it can be run against any version of that file. It was run on babashka.
