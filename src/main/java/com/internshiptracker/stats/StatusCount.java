package com.internshiptracker.stats;

import com.internshiptracker.application.ApplicationStatus;

/** Projection used by the group-by query in {@code JobApplicationRepository#countByStatus}. */
public record StatusCount(ApplicationStatus status, Long count) {
}
