package tn.esprit.espritconnect.opportunities.entity.enums;

public enum ApplicationStatus {
    PENDING, REVIEWING, ACCEPTED, REJECTED;

    /** Transitions autorisées : PENDING → REVIEWING → (ACCEPTED|REJECTED). Pas de retour. */
    public boolean canTransitionTo(ApplicationStatus next) {
        return switch (this) {
            case PENDING   -> next == REVIEWING || next == REJECTED;
            case REVIEWING -> next == ACCEPTED || next == REJECTED;
            case ACCEPTED, REJECTED -> false;
        };
    }
}
