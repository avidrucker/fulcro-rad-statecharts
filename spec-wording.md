# Which of Tony's requirements are unclear, and how they could read

For issue 35. Read on Dec 27 2026, `rad-parity` 9ec570f. **Drafts only. Nothing here is a rule, and nothing has been sent to Tony.**

**What was read:** the Requirements of the form, report, container and session specs, and of rp-02 to rp-11 and rp-13; the Requirements and Verification lists of the other older specs; Tony's 16 issues. The setup, demo, docs and critique files were only searched for vague words.

**How to read a draft:** MUST means always, MAY means optional ([BCP 14](https://www.rfc-editor.org/info/bcp14)). Where order matters, there is a numbered list, because BCP 14 has no word for order.

**The general rule already exists.** `CLAUDE.md` on `rad-parity` says "Goal: full parity with UISM RAD" (the original RAD), with a list of exceptions. So when a spec is silent, the original's behaviour is the goal. "Original" below means `fulcro-rad` 1.6.24.

## The six behind our open questions

### 1. After a save: which comes first? (issue 25, PR 37)

**The spec says this in two places, far apart.** `form-statechart.md` requirement 2: "Preserve all existing form behaviors". Its table of the old form, row `:event/saved`: "Updates history route …, calls `fo/triggers :saved`, runs `on-saved` txn, marks form pristine". rp-07 requirement 5 is about trigger timing but leaves `:saved` out.

**Problem:** the order is there, but only as a description of the old form.

> After a successful save, the form MUST do these in order:
> 1. update the URL;
> 2. apply the operations that the `:saved` trigger returns;
> 3. run the `:on-saved` transaction;
> 4. mark the form pristine.

- GIVEN a form whose `:saved` trigger empties the note, WHEN the save succeeds, THEN the form has no unsaved changes.
- **Meets it?** Original: yes. Tony's code today: **no**. PR 37: yes for steps 1, 2 and 4, read from its code and tested for 2 and 4. When exactly the `:on-saved` transaction of step 3 runs is not tested, in either version.
- **Tony decides:** if the trigger fills in a new value, this order makes it look saved although the server never got it.

### 2. Coming back to a report: which value wins? (issue 12)

**Text today:** rp-10 requirement 1: "Resume always re-initializes params from route params and control defaults".

**Problem:** it doesn't say of which visit. It doesn't mention the value the user typed, so read literally the default would replace it.

> On `:event/resume`, each control MUST take the first of these that has a value:
> 1. the route params or URL of **this** visit;
> 2. the value already on screen, unless the control has `:retain? false`;
> 3. the control's default.
>
> Route params of an earlier visit MUST NOT be used.

- GIVEN I opened the report with status "late" and then chose "paid", WHEN I leave and come back without a status, THEN the status is "paid".
- **Meets it?** Original: yes, this is the order in its `initialize-parameters`. Tony's code today: **no**.

### 3. May two records share a session? (issue 18, PR 32)

**Text today:** `session-id-convention.md` calls the conversion "collision-free", and asks that it "correctly round-trips for all ident value types". The docstring in `session.cljc` calls it "one-way" and "lossy".

**Problem:** the spec and the docstring contradict each other.

> Two different idents MUST NOT get the same session id.
> `session-id->ident` MUST return the ident that the session id was made from. *(Only if Tony still wants it.)*

- GIVEN two forms on one page with ids "1-23" and "12-3", WHEN I click Undo on one, THEN the other keeps its edits.
- **Meets it?** First sentence: Tony's code today **no**, PR 32 yes. Second sentence: **no** for both; neither has `session-id->ident`.
- **Tony decides:** is the way back still wanted?

### 4. What does `false` from `ro/load-cache-expired?` mean? (issue 22, PR 33)

**Text today:** the option's docstring: a non-nil result "will be used as the cache expiration logic. (NO NIL PUNNING!)". rp-10 requirement 12: "Incremental `cache-expired?` uses `boolean`, like the standard chart."

**Problem:** by the docstring, `false` means "keep the rows". By requirement 12, `false` counts the same as no answer. Both can't hold.

> **Either (docstring):** a `true` or `false` result MUST decide whether the cache is expired. Only `nil` means "use the normal check".
> **Or (rp-10, and the original):** only a true result has an effect. `false` and `nil` MUST both mean "use the normal check". The docstring MUST then say so.

- GIVEN rows that look stale and an option that returns `false`, WHEN I come back, THEN *either* the rows stay *or* they load again.
- **Meets it?** Tony's code today: "either" no, "or" yes in the standard report. PR 33: "either" yes, "or" no.
- **Tony decides** which one.

### 5. Page 2 after the filter changed (issue 23, PR 35)

**Text today:** rp-10 requirement 1: resume "either reloads (cache expired) or re-filters from cache", and its test uses a new route param "without a reload when the cache is valid". rp-04 requirement 6 clears the cached pages, but only for `:event/run`.

**Problem:** a server-paginated report can't filter from its cache, because the server does the filtering. The text doesn't leave this report out.

> When a server-paginated report resumes with different parameters, it MUST NOT show a page that was loaded with the old ones.
> rp-10 requirement 1's "without a reload" applies to standard and incremental reports only.

- GIVEN I saw pages 1 and 2 of the open bills, WHEN I come back for the paid bills and go to page 2, THEN page 2 shows only paid bills.
- **Meets it?** Original: **no**. Tony's code today: **no**. PR 35: yes.
- **Tony decides:** this goes further than parity.

### 6. Coming back to a dashboard (issue 24, PR 36)

**Text today:** `container-statechart.md`: "Container route params flow to children's parameter initialization", and "Route integration works (enter, resume, exit)". rp-05 requirement 7: route params and defaults are applied before the children start. The `:retain?` docs promise to keep the value, but only speak of a report.

**Problem:** "flow to" doesn't say on which visit. Nothing says what happens to a value the user typed in the dashboard.

> On `:event/resume`, a container MUST choose each control's value in the same order as a report (see 2).
> It MUST send its children the route params of **this** visit.

- GIVEN I typed "paid" in the dashboard, WHEN I leave and come back, THEN it still says "paid".
- **Meets it?** Original: **no** for the first sentence (it goes back to the default). Tony's code today: **no** for both. PR 36: yes for the first sentence.
- **Tony decides** the first sentence: this goes further than parity.

## Cases that no requirement covers

| Case | Nearest text | What is missing |
|---|---|---|
| The user types while a save is running (issue 7) | rp-07 requirement 6 covers *reload* during a save | what happens to the typed value, and whether the form is dirty afterwards |
| Run a report again while it loads (issue 8) | none found | ignore it, run it afterwards, or start over |

## Other unclear lines, less urgent

| Where | Text | Problem |
|---|---|---|
| `form-statechart.md`, verification 17 | "Public API functions … work unchanged" | the same file makes breaking changes to the triggers; "unchanged" needs that exception |
| `form-statechart.md`, verification 10 | "Dirty tracking works unchanged via fs/*" | no case that could fail |
| `report-statechart.md`, verification 8 | "uses cache when valid" | "valid" is not defined; see 4 |
| `report-statechart.md`, verification 5, 14, 16 | "correctly", "work correctly" | no expected result |
| `container-statechart.md`, verification 6 | "renders correctly with UI plugin layout" | no expected result |
| `rp-08`, requirement 6 | "hides or disables Save/Undo/add/delete" | which of the two; plugins may differ |
| `rad-hooks-conversion.md`, requirement 4 | "backward-compatible where possible" | who decides what is possible |
| `blob-statechart.md`, requirement 7 | "should be preserved or adapted" | allows anything |

The `rp-…` specs are mostly precise: they name the event, the result and a test.

## Our own tickets

Issues 1 to 8 and our questions name the steps and the result. The weak spot is "Is that intended?" without the options. Items 4 to 6 above show the fix: write out each possible answer as its own sentence.

## Proposal for Avi (not in use until he agrees)

1. **For our tickets, PRs and tests:** use MUST, MUST NOT, SHOULD and MAY in capitals for requirements, a numbered list where order matters, and one GIVEN / WHEN / THEN for each.
2. **For Tony:** don't ask him to rewrite specs or adopt BCP 14. Send only the sentence behind a question, with its picture, and let him say yes, no, or which one.
3. **Order:** first number 1. The spec already gives the order, so we expect it to be the easiest yes (our opinion). Then 2 and 3. Then 4. Numbers 5 and 6 last, because they go further than the original.
