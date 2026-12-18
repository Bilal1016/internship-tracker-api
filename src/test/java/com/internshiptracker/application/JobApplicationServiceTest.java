package com.internshiptracker.application;

import com.internshiptracker.application.dto.ApplicationResponse;
import com.internshiptracker.application.dto.CreateApplicationRequest;
import com.internshiptracker.application.dto.StatusUpdateRequest;
import com.internshiptracker.common.BusinessRuleException;
import com.internshiptracker.common.NotFoundException;
import com.internshiptracker.company.Company;
import com.internshiptracker.company.CompanyRepository;
import com.internshiptracker.user.User;
import com.internshiptracker.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    private static final Long OWNER_ID = 1L;
    private static final ZoneId ZONE = ZoneId.of("Europe/Istanbul");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    @Mock
    private JobApplicationRepository applicationRepository;
    @Mock
    private StatusChangeRepository statusChangeRepository;
    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private UserRepository userRepository;

    private JobApplicationService service;
    private User owner;
    private Company company;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
        service = new JobApplicationService(applicationRepository, statusChangeRepository, companyRepository,
                userRepository, fixedClock);
        owner = new User("ayse@example.com", "hash", "Ayşe Yılmaz");
        ReflectionTestUtils.setField(owner, "id", OWNER_ID);
        company = new Company(owner, "Acme", null, "İstanbul", null);
        ReflectionTestUtils.setField(company, "id", 10L);
    }

    @Test
    void createDefaultsToAppliedAndSetsAppliedDateToToday() {
        when(companyRepository.findByIdAndOwnerId(10L, OWNER_ID)).thenReturn(Optional.of(company));
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(owner);
        when(applicationRepository.save(any(JobApplication.class))).thenAnswer(inv -> persisted(inv.getArgument(0)));

        ApplicationResponse response = service.create(OWNER_ID,
                new CreateApplicationRequest(10L, "  Backend Intern ", null, null, null, null, null));

        assertThat(response.status()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(response.appliedDate()).isEqualTo(TODAY);
        assertThat(response.jobTitle()).isEqualTo("Backend Intern");

        ArgumentCaptor<StatusChange> change = ArgumentCaptor.forClass(StatusChange.class);
        verify(statusChangeRepository).save(change.capture());
        assertThat(change.getValue().getFromStatus()).isNull();
        assertThat(change.getValue().getToStatus()).isEqualTo(ApplicationStatus.APPLIED);
    }

    @Test
    void createAsWishlistLeavesAppliedDateEmpty() {
        when(companyRepository.findByIdAndOwnerId(10L, OWNER_ID)).thenReturn(Optional.of(company));
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(owner);
        when(applicationRepository.save(any(JobApplication.class))).thenAnswer(inv -> persisted(inv.getArgument(0)));

        ApplicationResponse response = service.create(OWNER_ID, new CreateApplicationRequest(
                10L, "Intern", ApplicationStatus.WISHLIST, null, null, null, null));

        assertThat(response.status()).isEqualTo(ApplicationStatus.WISHLIST);
        assertThat(response.appliedDate()).isNull();
    }

    @Test
    void createRejectsNonInitialStatus() {
        CreateApplicationRequest request = new CreateApplicationRequest(
                10L, "Intern", ApplicationStatus.INTERVIEW, null, null, null, null);

        assertThatThrownBy(() -> service.create(OWNER_ID, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("WISHLIST or APPLIED");
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void createFailsForCompanyOfAnotherUser() {
        when(companyRepository.findByIdAndOwnerId(99L, OWNER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(OWNER_ID,
                new CreateApplicationRequest(99L, "Intern", null, null, null, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void changeStatusAppliesValidTransitionAndRecordsHistory() {
        JobApplication app = existingApplication(ApplicationStatus.APPLIED);
        app.setFollowUpDate(TODAY.plusDays(3));
        when(applicationRepository.findByIdAndOwnerId(5L, OWNER_ID)).thenReturn(Optional.of(app));
        when(applicationRepository.saveAndFlush(app)).thenReturn(app);

        ApplicationResponse response = service.changeStatus(OWNER_ID, 5L,
                new StatusUpdateRequest(ApplicationStatus.INTERVIEW, "HR call scheduled"));

        assertThat(response.status()).isEqualTo(ApplicationStatus.INTERVIEW);
        assertThat(response.followUpDate()).isEqualTo(TODAY.plusDays(3));
        ArgumentCaptor<StatusChange> change = ArgumentCaptor.forClass(StatusChange.class);
        verify(statusChangeRepository).save(change.capture());
        assertThat(change.getValue().getFromStatus()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(change.getValue().getToStatus()).isEqualTo(ApplicationStatus.INTERVIEW);
        assertThat(change.getValue().getNote()).isEqualTo("HR call scheduled");
    }

    @Test
    void movingToTerminalStatusClearsFollowUpDate() {
        JobApplication app = existingApplication(ApplicationStatus.INTERVIEW);
        app.setFollowUpDate(TODAY.plusDays(2));
        when(applicationRepository.findByIdAndOwnerId(5L, OWNER_ID)).thenReturn(Optional.of(app));
        when(applicationRepository.saveAndFlush(app)).thenReturn(app);

        ApplicationResponse response = service.changeStatus(OWNER_ID, 5L,
                new StatusUpdateRequest(ApplicationStatus.REJECTED, null));

        assertThat(response.followUpDate()).isNull();
        assertThat(response.allowedNextStatuses()).isEmpty();
    }

    @Test
    void changeStatusRejectsInvalidTransition() {
        JobApplication app = existingApplication(ApplicationStatus.REJECTED);
        when(applicationRepository.findByIdAndOwnerId(5L, OWNER_ID)).thenReturn(Optional.of(app));

        assertThatThrownBy(() -> service.changeStatus(OWNER_ID, 5L,
                new StatusUpdateRequest(ApplicationStatus.INTERVIEW, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Cannot move an application from REJECTED to INTERVIEW");
        verify(statusChangeRepository, never()).save(any());
    }

    @Test
    void changeStatusRejectsSameStatus() {
        JobApplication app = existingApplication(ApplicationStatus.APPLIED);
        when(applicationRepository.findByIdAndOwnerId(5L, OWNER_ID)).thenReturn(Optional.of(app));

        assertThatThrownBy(() -> service.changeStatus(OWNER_ID, 5L,
                new StatusUpdateRequest(ApplicationStatus.APPLIED, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already in status");
    }

    @Test
    void followUpsRejectsOutOfRangeWindow() {
        assertThatThrownBy(() -> service.followUps(OWNER_ID, 400)).isInstanceOf(BusinessRuleException.class);
    }

    private JobApplication existingApplication(ApplicationStatus status) {
        JobApplication app = new JobApplication(owner, company, "Backend Intern", status);
        return persisted(app);
    }

    /** Simulates what JPA does on persist: assign an id and run the @PrePersist callback. */
    private static JobApplication persisted(JobApplication app) {
        ReflectionTestUtils.setField(app, "id", 5L);
        ReflectionTestUtils.setField(app, "createdAt", Instant.parse("2026-12-18T09:00:00Z"));
        ReflectionTestUtils.setField(app, "updatedAt", Instant.parse("2026-12-18T09:00:00Z"));
        return app;
    }
}
