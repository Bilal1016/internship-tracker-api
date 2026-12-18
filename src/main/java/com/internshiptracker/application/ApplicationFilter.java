package com.internshiptracker.application;

import java.time.LocalDate;

/**
 * Optional filters for listing applications; any null field is ignored.
 */
public record ApplicationFilter(
        ApplicationStatus status,
        Long companyId,
        String query,
        LocalDate appliedFrom,
        LocalDate appliedTo
) {
}
