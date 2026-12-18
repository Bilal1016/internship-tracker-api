package com.internshiptracker.stats;

import com.internshiptracker.application.ApplicationStatus;
import com.internshiptracker.application.JobApplicationRepository;
import com.internshiptracker.application.StatusChangeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class StatsService {

    static final int FOLLOW_UP_WINDOW_DAYS = 7;

    private static final Set<ApplicationStatus> RESPONDED = EnumSet.of(
            ApplicationStatus.INTERVIEW, ApplicationStatus.OFFER,
            ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED);

    private static final Set<ApplicationStatus> INTERVIEW_OR_LATER = EnumSet.of(
            ApplicationStatus.INTERVIEW, ApplicationStatus.OFFER, ApplicationStatus.ACCEPTED);

    private final JobApplicationRepository applicationRepository;
    private final StatusChangeRepository statusChangeRepository;
    private final Clock clock;

    public StatsService(JobApplicationRepository applicationRepository,
                        StatusChangeRepository statusChangeRepository,
                        Clock clock) {
        this.applicationRepository = applicationRepository;
        this.statusChangeRepository = statusChangeRepository;
        this.clock = clock;
    }

    public StatsResponse forUser(Long ownerId) {
        Map<ApplicationStatus, Long> byStatus = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            byStatus.put(status, 0L);
        }
        applicationRepository.countByStatus(ownerId)
                .forEach(row -> byStatus.put(row.status(), row.count()));

        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long submitted = total - byStatus.get(ApplicationStatus.WISHLIST);
        long responded = statusChangeRepository.countApplicationsThatReached(ownerId, RESPONDED);
        long interviewed = statusChangeRepository.countApplicationsThatReached(ownerId, INTERVIEW_OR_LATER);
        long followUps = applicationRepository.countByOwnerIdAndFollowUpDateLessThanEqualAndStatusNotIn(
                ownerId, LocalDate.now(clock).plusDays(FOLLOW_UP_WINDOW_DAYS), ApplicationStatus.terminalStatuses());

        return new StatsResponse(total, submitted, byStatus,
                percentage(responded, submitted), percentage(interviewed, submitted), followUps);
    }

    /** Percentage rounded to one decimal place; 0 when there is nothing to divide by. */
    static double percentage(long part, long whole) {
        if (whole == 0) {
            return 0.0;
        }
        return Math.round(part * 1000.0 / whole) / 10.0;
    }
}
