# Scenarios for PRs 31 to 37 (issue 49)

The key words MUST, MUST NOT, SHOULD, SHOULD NOT and MAY are to be interpreted as described in BCP 14 (RFC 2119, RFC 8174) when, and only when, they appear in all capitals.

Every rule (each Then, and each And after it) has one line below it:

- **Author:** who wrote the sentence. Claude wrote all of these, so a mistake in reading a source is Claude's.
- **Directed by:** the person who asked for this behavior. `Avi` where the rule rests on Tony's specs, because Avi asked that we follow them, and where Avi decided it. `???` where nobody asked: Claude found the problem and wrote down what seems right.
- **Status:** how firm it is.
  - ✅ `settled`: a spec or the original RAD says so
  - 👓 `our reading`: a spec or the original RAD says something general, and Claude applied it to this case
  - 📌 `for now`: decided, not finally
  - ❓ `open question`: written down as a question, not answered
  - 💡 `proposal`: nobody has confirmed it
  - ⚔️ `disputed`: one source says so, another says the opposite
- **Rests on:** one reference. `spec` is a file and line in Tony's `rad-parity` at 9ec570f, `rad` is a file in fulcro-rad 1.6.24, `issue` is an issue of this fork (`#` and a number: one comment in it). A few words are quoted only where the wording matters.
- **Against:** a reference that says otherwise, if there is one.
- **Checked by:** the test or the Team Axes story that shows whether it is met.

An unknown author, director or source is written `???`. That is allowed. The result lists those rules first, together with rules that a source speaks against and rules that the PR does not meet. **If something looks off, start there.**

**A MUST here is not Tony's MUST.** Claude chose the word, also where the rule rests on his spec. His specs name "AI" as their owner.

`python3 proof/scenarios.py` checks all of this, follows each reference, and writes `results/scenarios.md` with links.

`run_pr_tests.sh` runs each PR's own tests on the PR and on Tony's code, and writes `results/pr-tests.json`. The result for PR 31 is the build and Chrome run in issue 9.
