**Is this case covered by name? No.** No spec says what happens when a form's `:saved` trigger changes a field.

**Is it covered by a general rule? Yes, as written.** `form-statechart.md` (status: active), requirement 2:

> Preserve all existing form behaviors: load, create, edit, save, undo, cancel, route guarding, subform add/delete, dirty tracking

The same spec lists what the old code does after a save, in this order: calls `:saved`, runs `on-saved`, "marks form pristine". Tony's code today marks the form clean first. So by the text of requirement 2, today's code does **not** meet it, and PR 37's order does.

**This corrects issue 28,** which said the spec doesn't settle it. I had read the list of old behavior without weighing requirement 2.

**What supports that reading**
- `CLAUDE.md` and `TRACKER.md`: the goal is full parity with UISM RAD 1.6.24.
- `rp-07-form-lifecycle-parity.md`: "Match observable behavior, not structure." It fixes when `:started` and `:on-change` run, to match upstream.

**What is still open**
- `rp-07` doesn't mention when `:saved` runs, and `review-forms.md` rates this step "Works except URL". So Tony's own review didn't flag the new order.
- Where the specs allow a difference from the old behavior, they usually say so. I found no such note for this one.

**Escape hatches: the specs give two, and both work**

| What the app does | Tony's code today | PR 37 |
|---|---|---|
| Nothing special | change counts as unsaved | change counts as saved |
| Its own form chart (`sfo/statechart`), change should count as saved | works | works |
| Its own form chart, change should count as unsaved | works | works |
| The trigger marks the form clean itself | works | not needed |
| The trigger reports its change as an edit (`:event/attribute-changed`) | works, unsaved | works, unsaved, and the next save sends it |

- The own-chart hatch is in the specs: `form-statechart.md` requirement 4, and `rp-07` requirement 12, which will make it easier.
- The trigger's freedom to return any operations comes from the `sfo/triggers` docstring.
- So the order only decides the **default**. An app can get either result on either version.

**How it was done:** `form-statechart.md` and `rp-07` were read in full. The other specs, notes and `CLAUDE.md` files on `rad-parity` were searched for saving, triggers, clean and unsaved state, overrides, and rules about keeping old behavior, and the matching parts were read. Commit messages and the `attempt1` branch were searched too. The tests use a fake server, not a browser.

Script: [research/issue-30-specs](https://github.com/avidrucker/fulcro-rad-statecharts/tree/research/issue-30-specs), folder `research/issue-30`.
