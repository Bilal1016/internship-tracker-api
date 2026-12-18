package com.internshiptracker.application;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle of an application, modelled as a small state machine.
 *
 * <pre>
 * WISHLIST ──► APPLIED ──► INTERVIEW ──► OFFER ──► ACCEPTED
 *    │            │  └──────────┼──────────►│
 *    │            ├──► REJECTED ◄┘          │
 *    └────────────┴──► WITHDRAWN ◄──────────┘
 * </pre>
 *
 * ACCEPTED, REJECTED and WITHDRAWN are terminal.
 */
public enum ApplicationStatus {
    WISHLIST,
    APPLIED,
    INTERVIEW,
    OFFER,
    ACCEPTED,
    REJECTED,
    WITHDRAWN;

    public Set<ApplicationStatus> allowedNext() {
        return switch (this) {
            case WISHLIST -> EnumSet.of(APPLIED, WITHDRAWN);
            case APPLIED -> EnumSet.of(INTERVIEW, OFFER, REJECTED, WITHDRAWN);
            case INTERVIEW -> EnumSet.of(OFFER, REJECTED, WITHDRAWN);
            case OFFER -> EnumSet.of(ACCEPTED, WITHDRAWN);
            case ACCEPTED, REJECTED, WITHDRAWN -> EnumSet.noneOf(ApplicationStatus.class);
        };
    }

    public boolean canTransitionTo(ApplicationStatus target) {
        return allowedNext().contains(target);
    }

    public boolean isTerminal() {
        return allowedNext().isEmpty();
    }

    /** Statuses a new application may start in. */
    public boolean isValidInitial() {
        return this == WISHLIST || this == APPLIED;
    }

    public static Set<ApplicationStatus> terminalStatuses() {
        return EnumSet.of(ACCEPTED, REJECTED, WITHDRAWN);
    }
}
