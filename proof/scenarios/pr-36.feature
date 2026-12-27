@PR-36 @issue-5
Feature: Coming back to a dashboard

  Background:
    Given a dashboard whose status filter is "all" by default
    And the user types "paid" in the filter
    And the user leaves the dashboard

  Scenario: The user comes back without a link
    When the user comes back to the dashboard
    Then the filter SHOULD still be "paid"
      # Author: Claude | Directed by: ??? | Status: open question | Rests on: issue 24
      # Checked by: story "dashboard", step "back"

  Scenario: The user comes back through a link
    When the user comes back through a link with the status "open"
    Then the filter MUST be "open"
      # Author: Claude | Directed by: Avi | Status: our reading | Rests on: spec docs/ai/specs/container-statechart.md:31 "from route params, history params, or defaults"
      # Checked by: story "dashboard, new link", step "back"

  Scenario: The app does not want the filter to be kept
    Given the filter has `:retain? false`
    When the user comes back to the dashboard
    Then the filter MUST be "all"
      # Author: Claude | Directed by: ??? | Status: our reading | Rests on: rad com/fulcrologic/rad/report_options.cljc "the in-state value to be retained"
      # Checked by: test "GUARD: GIVEN the user changed a control that has `:retain? false`, WHEN they come back"
