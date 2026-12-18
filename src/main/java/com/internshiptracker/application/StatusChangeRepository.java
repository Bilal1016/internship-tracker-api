package com.internshiptracker.application;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface StatusChangeRepository extends JpaRepository<StatusChange, Long> {

    List<StatusChange> findAllByApplicationIdOrderByChangedAtAscIdAsc(Long applicationId);

    /**
     * Counts applications that ever reached one of the given statuses, using the history
     * rather than the current status (an application that reached INTERVIEW and was later
     * REJECTED still counts as "got an interview").
     */
    @Query("""
            select count(distinct sc.application.id)
            from StatusChange sc
            where sc.application.owner.id = :ownerId and sc.toStatus in :statuses
            """)
    long countApplicationsThatReached(@Param("ownerId") Long ownerId,
                                      @Param("statuses") Collection<ApplicationStatus> statuses);
}
