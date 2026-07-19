package com.medical.health.dto.report;

/** Patient registrations for one gender bucket. */
public record PatientRegistrationRow(String gender, long patientCount) {
}
