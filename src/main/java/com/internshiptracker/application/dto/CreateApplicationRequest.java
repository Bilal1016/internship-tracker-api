package com.internshiptracker.application.dto;

import com.internshiptracker.application.ApplicationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.time.LocalDate;

public record CreateApplicationRequest(
        @NotNull Long companyId,
        @NotBlank @Size(max = 150) String jobTitle,
        @Schema(description = "WISHLIST or APPLIED; defaults to APPLIED")
        ApplicationStatus status,
        @PastOrPresent LocalDate appliedDate,
        LocalDate followUpDate,
        @URL @Size(max = 500) String jobUrl,
        @Size(max = 4000) String notes
) {
}
