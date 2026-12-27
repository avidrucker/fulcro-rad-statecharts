# Concerns

Things that look wrong, but that Tony's specs don't settle. A concern is not a confirmed bug.

Agreement between the original RAD and the statecharts library is evidence. It is not confirmation.

## C-1: Two different records can share a session

- **Logged:** 2026-12-26, seen on `rad-parity` 9ec570f
- **What happens:** forms on ids that differ only in punctuation, such as "1-23" and "12-3", share a session if the app starts them with `start-form!`. Undo or Save on one acts on the other.
- **Tony's spec:** points both ways ("collision-free" and "lossy")
- **His other libraries:** both keep sessions apart
- **Research:** issue 27 ("Research: should two different records ever share a session?")
- **Question for Tony, with picture and tests:** issue 18
- **Status:** open

## C-2: A form has unsaved changes right after a save

- **Logged:** 2026-12-26, seen on `rad-parity` 9ec570f
- **What happens:** if a form's `:saved` trigger changes a field, the form is dirty right after a successful save.
- **Tony's spec:** only describes the order in the old code
- **His other libraries:** in both, the form is clean
- **Research:** issue 28 ("Research: should a form be clean after a save if its :saved trigger changed a field?")
- **Question for Tony, with picture and tests:** issue 25
- **Status:** open

## C-3: A statechart event can stay unprocessed until another one is sent

- **Logged:** 2026-12-26, in statecharts 1.4.0-RC19 (Tony's statecharts repo, not this one)
- **What happens:** with `:event-loop? :immediate`, an event sent just as another thread finishes its own events is queued, and nothing processes it.
- **Who it affects:** JVM tests with several threads. Not browsers.
- **Tony's docs:** not checked yet
- **Research, with a test that forces it:** issue 31 ("Research: a statechart event can stay unprocessed until another one is sent")
- **Status:** open

## C-4: The demo's test client counts a refused save as a success

- **Logged:** 2026-12-27, seen on `rad-parity` 9ec570f
- **What happens:** in the JVM demo tests, when the server refuses a save, the form drops what the user typed and says that nothing is unsaved.
- **Who it affects:** tests only. The browser app is built with RAD's own check for form errors.
- **Tony's spec:** says nothing about the test client
- **Test and fix:** issue 38 ("The demo's test client counts a refused save as a success"), branch `fix/demo-client-refused-saves`
- **Status:** open, not sent to Tony

## C-5: Starting a paged or an incrementally loaded report logs an error on the JVM

- **Logged:** 2026-12-27, seen on `rad-parity` 9ec570f
- **What happens:** `server_paginated_report.cljc` and `incrementally_loaded_report.cljc` give `data-model` a function with 2 arguments. The statecharts library calls it with 4, logs an `ArityException`, and goes on without the starting values. `report.cljc` and `form.cljc` use 4.
- **Who it affects:** seen for paged reports, in tests on the JVM. The incrementally loaded one is from reading the code. In a browser, ClojureScript ignores extra arguments, so nothing was seen there.
- **Does it change a result?** Not in the stories of issue 46: the JVM and Chrome show the same rows.
- **Tony's spec:** rp-19a says to always use 4 arguments or `& _` for such functions
- **Research:** no ticket yet
- **Status:** open, not sent to Tony

## C-6: Fast typing can lose a letter in a box that tells the form's chart

- **Logged:** 2026-12-27, seen in Chrome on the branch `prototype/two-lights` (issue 50), which is built on `rad-parity` 9ec570f
- **What happens:** with 0 or 20 ms between letters, 2 to 6 of 10 attempts at "Sally Ann Smith" lost a letter, in two runs. With 60 or 120 ms, 0 of 10. A box that writes to the form's data directly lost none.
- **Which box:** Fulcro's `StringBufferedInput` with `form/input-changed!`. This was a development build, and a test typed, not a person.
- **Guess, not tested:** the chart takes the edit in a moment later, and the box then goes back to the older text
- **Not checked:** the original RAD, a release build, and the boxes of the Semantic UI plugin
- **Research:** no ticket yet
- **Status:** open, not sent to Tony
