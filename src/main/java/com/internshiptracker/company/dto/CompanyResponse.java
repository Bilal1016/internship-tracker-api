package com.internshiptracker.company.dto;

import com.internshiptracker.company.Company;

import java.time.Instant;

public record CompanyResponse(
        Long id,
        String name,
        String website,
        String location,
        String notes,
        Instant createdAt
) {

    public static CompanyResponse from(Company company) {
        return new CompanyResponse(company.getId(), company.getName(), company.getWebsite(),
                company.getLocation(), company.getNotes(), company.getCreatedAt());
    }
}
