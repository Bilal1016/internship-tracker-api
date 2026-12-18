package com.internshiptracker.application;

import com.internshiptracker.stats.StatusCount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long>,
        JpaSpecificationExecutor<JobApplication> {

    /**
     * The entity graph fetches the company in the same query, avoiding the N+1 problem
     * when the list response includes the company name.
     */
    @Override
    @EntityGraph(attributePaths = "company")
    Page<JobApplication> findAll(Specification<JobApplication> spec, Pageable pageable);

    @EntityGraph(attributePaths = "company")
    Optional<JobApplication> findByIdAndOwnerId(Long id, Long ownerId);

    @EntityGraph(attributePaths = "company")
    List<JobApplication> findAllByOwnerIdAndFollowUpDateLessThanEqualAndStatusNotInOrderByFollowUpDateAsc(
            Long ownerId, LocalDate until, Collection<ApplicationStatus> excludedStatuses);

    long countByOwnerIdAndFollowUpDateLessThanEqualAndStatusNotIn(
            Long ownerId, LocalDate until, Collection<ApplicationStatus> excludedStatuses);

    long countByCompanyId(Long companyId);

    @Query("""
            select new com.internshiptracker.stats.StatusCount(a.status, count(a))
            from JobApplication a
            where a.owner.id = :ownerId
            group by a.status
            """)
    List<StatusCount> countByStatus(@Param("ownerId") Long ownerId);
}
