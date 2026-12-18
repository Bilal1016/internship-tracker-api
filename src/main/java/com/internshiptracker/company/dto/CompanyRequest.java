package com.internshiptracker.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record CompanyRequest(
        @NotBlank @Size(max = 150) String name,
        @URL @Size(max = 255) String website,
        @Size(max = 150) String location,
        @Size(max = 2000) String notes
) {
}
