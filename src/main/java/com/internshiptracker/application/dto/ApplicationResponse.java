package com.internshiptracker.application.dto;

import com.internshiptracker.application.ApplicationStatus;
import com.internshiptracker.application.JobApplication;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

public record ApplicationResponse(
        Long id,
        Long companyId,
        String companyName,
        String jobTitle,
        ApplicationStatus status,
        Set<ApplicationStatus> allowedNextStatuses,
        LocalDate appliedDate,
        LocalDate followUpDate,
        String jobUrl,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {

    public static ApplicationResponse from(JobApplication app) {
        return new ApplicationResponse(
                app.getId(),
                app.getCompany().getId(),
                app.getCompany().getName(),
                app.getJobTitle(),
                app.getStatus(),
                app.getStatus().allowedNext(),
                app.getAppliedDate(),
                app.getFollowUpDate(),
                app.getJobUrl(),
                app.getNotes(),
                app.getCreatedAt(),
                app.getUpdatedAt());
    }
}
