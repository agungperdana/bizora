Feature: Sales (example data)

  Background:
    Given a signed-in user is on the Sales page

  Scenario: Browse example sales
    Then an "Example data" notice is shown
    And sales are listed in small icons, large icons or details view
    And they can be searched

  Scenario: Summary
    Then the total and average of the sales are shown

  Scenario: Sale details
    When a sale is selected
    Then its details are shown in the details pane
