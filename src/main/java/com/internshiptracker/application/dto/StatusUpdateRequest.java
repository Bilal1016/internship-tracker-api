package com.internshiptracker.application.dto;

import com.internshiptracker.application.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StatusUpdateRequest(
        @NotNull ApplicationStatus status,
        @Size(max = 500) String note
) {
}
