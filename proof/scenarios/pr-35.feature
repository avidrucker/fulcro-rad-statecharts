@PR-35 @issue-4
Feature: Coming back to a report whose pages come from the server

  Background:
    Given a report that shows 2 tickets on a page
    And the user has seen pages 1 and 2 with the filter "open"
    And the user leaves the report

  Scenario: The user comes back with another filter
    When the user comes back with the filter "paid" and goes to page 2
    Then page 2 MUST show only tickets that fit the filter "paid"
      # Author: Claude | Directed by: ??? | Status: open question | Rests on: issue 23
      # Checked by: story "pages, other filter", step "back, page 2"

  Scenario: Somebody added a ticket in the meantime
    Given a new open ticket on the server
    When the user comes back with the filter "open" and goes to page 2
    Then page 2 MUST show the tickets that are on page 2 in the database now
      # Author: Claude | Directed by: ??? | Status: open question | Rests on: issue 23
      # Checked by: story "pages, new ticket", step "back, page 2"

  Scenario: The user goes back and forth within one visit
    Given the user came back and has seen pages 1 and 2 again
    When the user goes to both pages once more
    Then the report MUST NOT load them again
      # Author: Claude | Directed by: Avi | Status: settled | Rests on: spec docs/ai/specs/report-statechart.md:80 "navigating to a cached page avoids re-load"
      # Checked by: test "GUARD: GIVEN the user came back and has seen pages 1 and 2, WHEN they go to both pages again"
