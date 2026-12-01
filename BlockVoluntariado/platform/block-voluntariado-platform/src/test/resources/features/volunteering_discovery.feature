Feature: Volunteering Registration, Authentication, and Discovery (HU07, HU09, HU35, HU01, HU02)

  Scenario: NGO publishes a volunteering opportunity and a student discovers it by cause
    Given an NGO account is registered and authenticated
    When the NGO creates and publishes a volunteering opportunity for cause "Environment" in district "Chorrillos"
    And a student account registers, signs in, and queries opportunities for cause "Environment"
    Then the published opportunity is returned in the catalog with available spots
