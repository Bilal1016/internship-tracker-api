package com.internshiptracker.stats;

import com.internshiptracker.application.ApplicationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

public record StatsResponse(
        long totalApplications,
        @Schema(description = "Applications actually sent (everything except WISHLIST)")
        long submittedApplications,
        Map<ApplicationStatus, Long> byStatus,
        @Schema(description = "% of submitted applications that got any reply (interview, offer or rejection)")
        double responseRate,
        @Schema(description = "% of submitted applications that reached the interview stage or further")
        double interviewRate,
        @Schema(description = "Active applications with a follow-up due within 7 days (or overdue)")
        long upcomingFollowUps
) {
}
