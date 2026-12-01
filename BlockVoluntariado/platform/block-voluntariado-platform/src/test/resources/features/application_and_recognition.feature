Feature: Volunteer Application, Attendance Accreditation, and Certificate Verification (HU21, HU41, HU45, HU19)

  Scenario: Student applies, gets accepted, completes attendance, and receives a verifiable certificate
    Given a published volunteering opportunity with 5 vacancies
    And an authenticated student with an initialized volunteer profile
    When the student applies to the volunteering opportunity
    And the NGO accepts the application and records 5 hours of attendance
    And the NGO issues a digital certificate for the volunteer
    Then public verification of the certificate succeeds with SHA-256 and HMAC-SHA256 integrity confirmed
