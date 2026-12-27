@PR-31 @issue-9
Feature: The ClojureScript tests can run

  Scenario: A developer runs the ClojureScript tests
    Given the branch `rad-parity`
    When a developer runs `pnpm exec shadow-cljs compile ci-tests`, and then the tests in Chrome
    Then the build MUST finish with 0 warnings
      # Author: Claude | Directed by: Avi | Status: settled | Rests on: spec docs/ai/specs/rad-parity/rp-01-test-harness-and-packaging.md:59 "compile with 0 warnings"
      # Checked by: issue 9
    And the tests MUST pass
      # Author: Claude | Directed by: Avi | Status: settled | Rests on: spec docs/ai/specs/rad-parity/rp-01b-test-harness-followups.md:46 "CLJS `ci-tests` + karma are green"
      # Checked by: issue 9
