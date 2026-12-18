package com.internshiptracker.application.dto;

import com.internshiptracker.application.ApplicationStatus;
import com.internshiptracker.application.StatusChange;

import java.time.Instant;

public record StatusChangeResponse(
        ApplicationStatus fromStatus,
        ApplicationStatus toStatus,
        String note,
        Instant changedAt
) {

    public static StatusChangeResponse from(StatusChange change) {
        return new StatusChangeResponse(change.getFromStatus(), change.getToStatus(), change.getNote(),
                change.getChangedAt());
    }
}
