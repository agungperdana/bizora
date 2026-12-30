Feature: Products (example data)

  Background:
    Given a signed-in user is on the Products page

  Scenario: Browse example products
    Then an "Example data" notice is shown
    And products are listed in large icons or details view
    And they can be searched

  Scenario: Product details
    When a product is selected
    Then its details are shown in the details pane

  Scenario: Low stock
    Given a product with 10 or fewer in stock
    Then it is marked as low stock
