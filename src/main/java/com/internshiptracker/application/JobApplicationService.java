package com.internshiptracker.application;

import com.internshiptracker.application.dto.ApplicationResponse;
import com.internshiptracker.application.dto.CreateApplicationRequest;
import com.internshiptracker.application.dto.StatusChangeResponse;
import com.internshiptracker.application.dto.StatusUpdateRequest;
import com.internshiptracker.application.dto.UpdateApplicationRequest;
import com.internshiptracker.common.BusinessRuleException;
import com.internshiptracker.common.NotFoundException;
import com.internshiptracker.common.PageResponse;
import com.internshiptracker.company.Company;
import com.internshiptracker.company.CompanyRepository;
import com.internshiptracker.user.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class JobApplicationService {

    private final JobApplicationRepository applicationRepository;
    private final StatusChangeRepository statusChangeRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public JobApplicationService(JobApplicationRepository applicationRepository,
                                 StatusChangeRepository statusChangeRepository,
                                 CompanyRepository companyRepository,
                                 UserRepository userRepository,
                                 Clock clock) {
        this.applicationRepository = applicationRepository;
        this.statusChangeRepository = statusChangeRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    public PageResponse<ApplicationResponse> search(Long ownerId, ApplicationFilter filter, Pageable pageable) {
        return PageResponse.of(
                applicationRepository.findAll(ApplicationSpecifications.build(ownerId, filter), pageable),
                ApplicationResponse::from);
    }

    public ApplicationResponse get(Long ownerId, Long id) {
        return ApplicationResponse.from(findOwned(ownerId, id));
    }

    @Transactional
    public ApplicationResponse create(Long ownerId, CreateApplicationRequest request) {
        ApplicationStatus status = request.status() == null ? ApplicationStatus.APPLIED : request.status();
        if (!status.isValidInitial()) {
            throw new BusinessRuleException("A new application must start as WISHLIST or APPLIED, not " + status);
        }

        Company company = findOwnedCompany(ownerId, request.companyId());
        JobApplication app = new JobApplication(userRepository.getReferenceById(ownerId), company,
                request.jobTitle().trim(), status);
        app.setAppliedDate(request.appliedDate());
        app.setFollowUpDate(request.followUpDate());
        app.setJobUrl(request.jobUrl());
        app.setNotes(request.notes());
        if (status == ApplicationStatus.APPLIED && app.getAppliedDate() == null) {
            app.setAppliedDate(today());
        }

        JobApplication saved = applicationRepository.save(app);
        statusChangeRepository.save(new StatusChange(saved, null, status, "Application created"));
        return ApplicationResponse.from(saved);
    }

    @Transactional
    public ApplicationResponse update(Long ownerId, Long id, UpdateApplicationRequest request) {
        JobApplication app = findOwned(ownerId, id);
        if (!app.getCompany().getId().equals(request.companyId())) {
            app.setCompany(findOwnedCompany(ownerId, request.companyId()));
        }
        app.setJobTitle(request.jobTitle().trim());
        app.setAppliedDate(request.appliedDate());
        app.setFollowUpDate(request.followUpDate());
        app.setJobUrl(request.jobUrl());
        app.setNotes(request.notes());
        // Flush so updatedAt/version in the response reflect the saved row.
        return ApplicationResponse.from(applicationRepository.saveAndFlush(app));
    }

    /**
     * Moves an application to a new status, enforcing the {@link ApplicationStatus} state machine
     * and recording the change in the history.
     */
    @Transactional
    public ApplicationResponse changeStatus(Long ownerId, Long id, StatusUpdateRequest request) {
        JobApplication app = findOwned(ownerId, id);
        ApplicationStatus from = app.getStatus();
        ApplicationStatus to = request.status();

        if (from == to) {
            throw new BusinessRuleException("Application is already in status " + to);
        }
        if (!from.canTransitionTo(to)) {
            throw new BusinessRuleException("Cannot move an application from " + from + " to " + to
                    + ". Allowed: " + from.allowedNext());
        }

        app.setStatus(to);
        if (to == ApplicationStatus.APPLIED && app.getAppliedDate() == null) {
            app.setAppliedDate(today());
        }
        if (to.isTerminal()) {
            app.setFollowUpDate(null); // nothing left to follow up on
        }

        statusChangeRepository.save(new StatusChange(app, from, to, request.note()));
        return ApplicationResponse.from(applicationRepository.saveAndFlush(app));
    }

    public List<StatusChangeResponse> history(Long ownerId, Long id) {
        JobApplication app = findOwned(ownerId, id);
        return statusChangeRepository.findAllByApplicationIdOrderByChangedAtAscIdAsc(app.getId()).stream()
                .map(StatusChangeResponse::from)
                .toList();
    }

    /** Active applications whose follow-up date is overdue or within the next {@code days} days. */
    public List<ApplicationResponse> followUps(Long ownerId, int days) {
        if (days < 0 || days > 365) {
            throw new BusinessRuleException("days must be between 0 and 365");
        }
        return applicationRepository
                .findAllByOwnerIdAndFollowUpDateLessThanEqualAndStatusNotInOrderByFollowUpDateAsc(
                        ownerId, today().plusDays(days), ApplicationStatus.terminalStatuses())
                .stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @Transactional
    public void delete(Long ownerId, Long id) {
        applicationRepository.delete(findOwned(ownerId, id));
    }

    private JobApplication findOwned(Long ownerId, Long id) {
        return applicationRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new NotFoundException("Application", id));
    }

    private Company findOwnedCompany(Long ownerId, Long companyId) {
        return companyRepository.findByIdAndOwnerId(companyId, ownerId)
                .orElseThrow(() -> new NotFoundException("Company", companyId));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
