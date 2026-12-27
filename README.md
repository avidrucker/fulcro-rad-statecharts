# Tony's issues and PRs, read on Dec 27 2026

Notes on all 16 issues and all 22 PRs of `fulcrologic/fulcro-rad-statecharts`, one file each in `issues/` and `pulls/` (PRs 31 to 37 share one file). Written in our own words from the public pages, with short quotes. The pages themselves are the source.

**Not read:** four of the eight comments on PR 15 (about tests); the closing comments on PRs 19 and 21; the end of one comment on PR 22; the folded, resolved threads on PR 23.

## What matters for our work

1. **The goal is written down.** `CLAUDE.md` on `rad-parity` (commit ec5616c): "Goal: full parity with UISM RAD". "UISM RAD" is the original RAD. The same file lists his "binding human decisions", which are the exceptions: `fo/confirm` and `fo/silent-abandon?` are dropped.
2. **He has used original RAD as the measure.** He dropped report triggers because "upstream never had report triggers" (rp-10 requirement 7, commit c5530b9). Issues 1, 3, 4, 8, 9, 12, 29 and 30 all call something wrong because the original did it and this version does not.
3. **This does not settle our questions by itself.** None of these pages discusses the exact cases in our questions. Where a spec says something different from the original, as rp-10 requirement 12 does for PR 33, the spec is more specific.
4. **Issues 1 to 13 were written by an AI agent** (his comment on issue 12). He reviewed the PRs that came from them. Issues 29 and 30 came later; the pages don't say how they were written.
5. **A report ignores the unmount event from its dashboard.** The test files and `critique-consolidated.md` (S3) list this as known. It may be connected to our issue 12, where a dashboard's reports keep the values of the first link. We have not tested that connection.
6. **Reports keep `rstate` for their routes on purpose**, "for caching and resume parity" (rp-04).

## What he asks of tests, from his reviews

- Every assertion must break if its description becomes false.
- Prove what the function does; do not count operations, and do not only check that something is absent.
- Assert the exact operations in order when order matters.
- Test the chart's structure (Tier 1) and the expression functions (Tier 2).
- Cover the edge cases: the option is missing, returns nil, returns an empty vector.
- One specification per function, with a component per case.
- Seal with `:covers` metadata. On Dec 27 2026 none of the 101 specifications on `rad-parity` had it, and none of the specifications in PRs 32 to 37 do either.
- One subject per PR.
