package tn.esprit.espritconnect.opportunities.exception;

import tn.esprit.espritconnect.opportunities.entity.enums.ApplicationStatus;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(ApplicationStatus current, ApplicationStatus target) {
        super("Transition de statut interdite : " + current + " → " + target);
    }
}
