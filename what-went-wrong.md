# What went wrong

Mistakes in our own work on this fork: what we said or did, what was true, and why it happened. It is about our research, tests and wording, not about Tony's code.

This file records facts. It has no rules. "Why" is Claude's reading of the cause, unless a test is named. Details are in the linked issues, not here.

## Short version

- **Two reported bugs were not real:** issue 11 and issue 26. No fix was built for either.
- **Five PRs were opened before Tony confirmed that he sees a bug:** PRs 32, 33, 35, 36 and 37. The behavior in each is real and was seen in a browser. Whether it is wrong is still an open question to Tony.
- **One of those five goes against Tony's spec:** PR 33, see W-9.
- **The most common causes:** the test setup was not like a real app, and a word was used before we agreed on what it means.

## A. Bugs that were not real

### W-1: "An incrementally loaded report never keeps its cache" (issue 11)

- **We said:** the report loads all its rows again on every visit.
- **True:** in a real browser it keeps them.
- **Why:** our test processed transactions and chart events at once. Of four timing combinations, only that one shows the problem. The Chrome run in CI used the same setup, so it looked like a second proof and was not one.
- **Missed hint:** the issue said "Probably … but I have not verified this" about the cause, and stayed labelled as a bug.
- **Noticed by:** the browser run for issue 34 ("Before-and-after pictures"), about a day and a half after we reported it.

### W-2: "A container can't find its child reports" (issue 26)

- **We said:** a container's report doesn't show.
- **True:** our own demo left out the container's initial state.
- **Why:** the demo page was new and had never been seen working. There was no control for the setup itself.

## B. Real behavior, described wrongly

### W-3: the old link value (issue 12)

- **We said:** a report brings back the first link's filter.
- **True:** not when the report is opened by normal routing. It happens on dashboards, and there a *new* link is ignored too, which we had missed.
- **Why:** we called the start function directly and didn't list the ways a user gets to the screen.

### W-4: the lost edit (issue 7)

- **We said:** the typed text is lost during a save.
- **True, and worse:** the text stays on the screen and looks saved. It is gone after a reload.
- **Why:** the test looked at the stored data, not at the screen.

### W-5: pictures without the "after" side (issues 18, 22, 23, 24, 25)

- **We said:** they have before-and-after pictures.
- **True:** they only showed today's behavior.
- **Why:** nobody looked at the old pictures again before listing them as done.

## C. Unclear words

### W-6: "matches the spec" (PRs 32, 34 and 37)

- **We said:** PRs 32 and 37 match Tony's specs, and an early version of PR 34 meets its requirement.
- **True:** PR 32: his spec says "collision-free" and his docstring says "lossy". PR 34: that version did not meet "not dirty"; the current one does. PR 37: see W-7.
- **Why:** "matches" was used for three things: a written requirement, a description of the old code, and "nothing forbids it".

### W-7: is a form "clean" after a save? (PR 37, issues 25, 28, 29 and 30)

- **We said, in this order:** the spec confirms PR 37. Then: the spec doesn't settle it. Then: Tony's order is better. Then: a general rule in the spec favors PR 37.
- **True:** Tony has not confirmed any of it. "Clean" has two meanings here: "the save is done", and "the server has these values". They give opposite answers when the app changes a field after the save.
- **Why:** PR 37 was built before we asked what "clean" should mean. Each round of research read only a part of the specs, and its result was stated too firmly.

- **Settled as far as the spec goes, in issue 30:** `form-statechart.md` requirement 2 asks to preserve the old form's behaviors, and its table of the old form gives the order: call the `:saved` trigger, run `on-saved`, mark the form pristine. PR 37 has that order for the trigger and the marking.
- **And again (Dec 27, issue 35):** we "found" this a second time, and wrote on issues 25 and 28 that we had missed it. We had not: issue 30 already said it. The cause was starting from a summary instead of from our own notes. Both comments are corrected.

### W-8: "bug"

- **We said:** issues 2, 4 and 5 have the label "bug".
- **True:** they describe behavior that surprised us. No spec calls it wrong. For issues 2 and 4, the original RAD does the same.
- **Why:** we had no separate word for "surprising, not confirmed".

### W-9: a PR against the spec (PR 33)

- **What happened:** PR 33 makes a report keep its rows when the app's own function returns `false`.
- **True:** `rp-10`, requirement 12, keeps today's behavior, in which `false` is ignored. The option's docstring says the opposite of that requirement. So Tony's own texts disagree, and we built on one of them.
- **Why:** the specs were compared with the PRs only after the PRs were opened (issue 14, "Check PRs 31 to 37 against Tony's specs").

## D. Unreliable tests

### W-10: tests that failed now and then (issue 10)

- **What happened:** Tony's demo tests failed at random, also on our PRs. For a while, one of the two failures was recorded as unexplained.
- **True:** both had one cause: the test went on while a server reply was still being handled.
- **Why it took long:** we counted failures over tens of thousands of runs before we recorded what happens in what order. That recording showed the cause at once.

### W-11: one setup for almost all our unit tests (issue 33)

- **What happened:** most of our unit tests use the same instant setup that caused W-1.
- **Checked (Dec 27, issue 33):** the tests of PRs 32 to 37 and of issue 12 give the same result with real queues, check for check. The false bug of W-1 disappears there, so the queued setup does tell the difference.

### W-12: almost a second false bug (issue 33)

- **What happened:** with the real server, a refused save wiped what the user had typed. It looked like a serious bug in the library.
- **True:** the demo's JVM test client counts a refusal as a success. The browser app doesn't. See concern C-4.
- **Why it was caught:** the same case ran on both libraries in one setup, and both kept the text. So "real server" is not the same as "real app".

## Where each fix stands

"Shown" means: seen in a real browser with the demo's real web server. For PR 31 it is the real test build.

| Change | Problem shown | Tony's spec asks for it | Tony confirmed it |
|---|---|---|---|
| PR 31, test build | yes | yes | no answer yet |
| PR 32, session ids | yes | no: his texts disagree | no answer yet |
| PR 33, cached rows | yes | **no: his spec asks for today's behavior**, see W-9 | no answer yet |
| PR 34, address form | yes | yes | no answer yet |
| PR 35, page 2 | yes | no: silent | no answer yet |
| PR 36, dashboard filter | yes | no: silent | no answer yet |
| PR 37, clean after a save | yes | yes, by requirement 2 and the table of the old form, see W-7 | no answer yet |
| Issue 12, trial fix | yes, on dashboards | a new link: yes. The old value: not by name | not asked yet |
| Issue 10, test fix | yes | not needed, only tests change | not sent yet |
