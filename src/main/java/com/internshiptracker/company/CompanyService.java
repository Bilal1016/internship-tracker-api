package com.internshiptracker.company;

import com.internshiptracker.application.JobApplicationRepository;
import com.internshiptracker.common.ConflictException;
import com.internshiptracker.common.NotFoundException;
import com.internshiptracker.company.dto.CompanyRequest;
import com.internshiptracker.company.dto.CompanyResponse;
import com.internshiptracker.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final JobApplicationRepository applicationRepository;
    private final UserRepository userRepository;

    public CompanyService(CompanyRepository companyRepository, JobApplicationRepository applicationRepository,
                          UserRepository userRepository) {
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
    }

    public List<CompanyResponse> list(Long ownerId) {
        return companyRepository.findAllByOwnerIdOrderByNameAsc(ownerId).stream()
                .map(CompanyResponse::from)
                .toList();
    }

    public CompanyResponse get(Long ownerId, Long id) {
        return CompanyResponse.from(findOwned(ownerId, id));
    }

    @Transactional
    public CompanyResponse create(Long ownerId, CompanyRequest request) {
        String name = request.name().trim();
        if (companyRepository.existsByOwnerIdAndNameIgnoreCase(ownerId, name)) {
            throw new ConflictException("You already have a company named '" + name + "'");
        }
        Company company = new Company(userRepository.getReferenceById(ownerId), name,
                request.website(), request.location(), request.notes());
        return CompanyResponse.from(companyRepository.save(company));
    }

    @Transactional
    public CompanyResponse update(Long ownerId, Long id, CompanyRequest request) {
        Company company = findOwned(ownerId, id);
        String name = request.name().trim();
        if (companyRepository.existsByOwnerIdAndNameIgnoreCaseAndIdNot(ownerId, name, id)) {
            throw new ConflictException("You already have a company named '" + name + "'");
        }
        company.update(name, request.website(), request.location(), request.notes());
        return CompanyResponse.from(company);
    }

    @Transactional
    public void delete(Long ownerId, Long id) {
        Company company = findOwned(ownerId, id);
        long applicationCount = applicationRepository.countByCompanyId(id);
        if (applicationCount > 0) {
            throw new ConflictException("Company has " + applicationCount
                    + " application(s); delete them first");
        }
        companyRepository.delete(company);
    }

    Company findOwned(Long ownerId, Long id) {
        return companyRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Company", id));
    }
}
