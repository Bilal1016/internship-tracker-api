package com.internshiptracker.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.time.LocalDate;

/**
 * Full replacement of the editable fields. The status is deliberately not here:
 * it can only change through {@code PATCH /api/applications/{id}/status} so every change is validated and logged.
 */
public record UpdateApplicationRequest(
        @NotNull Long companyId,
        @NotBlank @Size(max = 150) String jobTitle,
        @PastOrPresent LocalDate appliedDate,
        LocalDate followUpDate,
        @URL @Size(max = 500) String jobUrl,
        @Size(max = 4000) String notes
) {
}
