package com.internshiptracker.company;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    List<Company> findAllByOwnerIdOrderByNameAsc(Long ownerId);

    /**
     * Scoping lookups by owner means another user's company is indistinguishable from a
     * non-existent one (404), so ids of other users' data are never leaked.
     */
    Optional<Company> findByIdAndOwnerId(Long id, Long ownerId);

    boolean existsByOwnerIdAndNameIgnoreCase(Long ownerId, String name);

    boolean existsByOwnerIdAndNameIgnoreCaseAndIdNot(Long ownerId, String name, Long id);
}
