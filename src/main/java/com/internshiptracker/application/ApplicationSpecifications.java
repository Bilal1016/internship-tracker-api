package com.internshiptracker.application;

import com.internshiptracker.company.Company;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Composable query filters for the application list endpoint (JPA Criteria API).
 */
public final class ApplicationSpecifications {

    private ApplicationSpecifications() {
    }

    public static Specification<JobApplication> build(Long ownerId, ApplicationFilter filter) {
        Specification<JobApplication> spec = ownedBy(ownerId);
        if (filter.status() != null) {
            spec = spec.and(hasStatus(filter.status()));
        }
        if (filter.companyId() != null) {
            spec = spec.and(atCompany(filter.companyId()));
        }
        if (filter.query() != null && !filter.query().isBlank()) {
            spec = spec.and(matchesText(filter.query()));
        }
        if (filter.appliedFrom() != null) {
            spec = spec.and(appliedOnOrAfter(filter.appliedFrom()));
        }
        if (filter.appliedTo() != null) {
            spec = spec.and(appliedOnOrBefore(filter.appliedTo()));
        }
        return spec;
    }

    static Specification<JobApplication> ownedBy(Long ownerId) {
        return (root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId);
    }

    static Specification<JobApplication> hasStatus(ApplicationStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<JobApplication> atCompany(Long companyId) {
        return (root, query, cb) -> cb.equal(root.get("company").get("id"), companyId);
    }

    /** Case-insensitive search in the job title or the company name. */
    static Specification<JobApplication> matchesText(String text) {
        String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> {
            Join<JobApplication, Company> company = root.join("company", JoinType.INNER);
            return cb.or(
                    cb.like(cb.lower(root.<String>get("jobTitle")), pattern, '\\'),
                    cb.like(cb.lower(company.<String>get("name")), pattern, '\\'));
        };
    }

    static Specification<JobApplication> appliedOnOrAfter(LocalDate from) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("appliedDate"), from);
    }

    static Specification<JobApplication> appliedOnOrBefore(LocalDate to) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("appliedDate"), to);
    }

    /** Treat user-typed % and _ literally instead of as wildcards. */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
