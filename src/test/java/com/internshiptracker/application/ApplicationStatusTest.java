package com.internshiptracker.application;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationStatusTest {

    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @CsvSource({
            "WISHLIST, APPLIED",
            "WISHLIST, WITHDRAWN",
            "APPLIED, INTERVIEW",
            "APPLIED, OFFER",
            "APPLIED, REJECTED",
            "INTERVIEW, OFFER",
            "INTERVIEW, REJECTED",
            "OFFER, ACCEPTED",
            "OFFER, WITHDRAWN"
    })
    void allowsValidTransitions(ApplicationStatus from, ApplicationStatus to) {
        assertThat(from.canTransitionTo(to)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} is rejected")
    @CsvSource({
            "WISHLIST, INTERVIEW",
            "WISHLIST, OFFER",
            "APPLIED, WISHLIST",
            "INTERVIEW, APPLIED",
            "OFFER, REJECTED",
            "REJECTED, INTERVIEW",
            "ACCEPTED, WITHDRAWN",
            "WITHDRAWN, APPLIED"
    })
    void rejectsInvalidTransitions(ApplicationStatus from, ApplicationStatus to) {
        assertThat(from.canTransitionTo(to)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"ACCEPTED", "REJECTED", "WITHDRAWN"})
    void terminalStatusesHaveNoNextStatus(ApplicationStatus status) {
        assertThat(status.isTerminal()).isTrue();
        assertThat(status.allowedNext()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(ApplicationStatus.class)
    void noStatusCanTransitionToItself(ApplicationStatus status) {
        assertThat(status.canTransitionTo(status)).isFalse();
    }

    @Test
    void onlyWishlistAndAppliedAreValidInitialStatuses() {
        assertThat(ApplicationStatus.WISHLIST.isValidInitial()).isTrue();
        assertThat(ApplicationStatus.APPLIED.isValidInitial()).isTrue();
        assertThat(ApplicationStatus.INTERVIEW.isValidInitial()).isFalse();
        assertThat(ApplicationStatus.OFFER.isValidInitial()).isFalse();
    }
}
