Feature: Product management

  Background:
    Given a signed-in user with PRODUCT_VIEW is on the Products page

  Scenario: Browse persisted products
    Then saved products are listed in small icons, large icons or details view
    And products can be searched by name, type, identifier, unit or status
    And no sample products or stock balances are shown
    When a product is selected
    Then its details and relationship counts appear in the details pane

  Scenario: Create a product
    Given the user has PRODUCT_CREATE
    And a unit of measure exists in Catalogs
    When the user saves a name, product type, unit and optional lifecycle dates and comment
    Then the product is persisted and appears in the list
    And its type and unit remain fixed after creation

  Scenario: Manage the full product model
    Given the user has PRODUCT_UPDATE
    When the user opens a product
    Then tabs show details, identifiers, components, classifications, features, prices, costs and suppliers
    And each relationship can be added, edited or removed
    And prices support currency, sale type, scope restrictions and inclusive quantity and order-value bounds
    And blank dates and scope restrictions are explicitly unrestricted
    And supplier, organization, customer, party and geography IDs remain external symbolic references

  Scenario: Manage product catalogs
    Given the user has PRODUCT_MANAGE_CATALOGS
    When the user opens Catalogs
    Then units, category hierarchies and feature definitions can be created, edited or removed
    And direct positive conversion factors can be managed between units of the same dimension
    And reverse and chained conversions are not created automatically

  Scenario Outline: Preserve relationship invariants
    When the user attempts <invalid change>
    Then the change is rejected with an error and saved data is unchanged

    Examples:
      | invalid change                                      |
      | a component reference to a missing product           |
      | a component cycle in intersecting effective periods  |
      | a cyclic category parent                            |
      | a relationship overlapping an existing period       |
      | overlapping primary classifications                 |

  Scenario: Preserve exact values
    When a numeric value needs more than 12 decimal places or exceeds database precision
    Then the change is rejected instead of silently rounding

  Scenario: Protect referenced records
    When a user tries to remove a referenced product, unit, category or feature
    Then the change is rejected with an error

  Scenario: View-only access
    Given the user has only PRODUCT_VIEW
    Then all saved details and relationships can be inspected
    And product and catalog mutation controls are hidden
    And mutation calls are denied by the application service
