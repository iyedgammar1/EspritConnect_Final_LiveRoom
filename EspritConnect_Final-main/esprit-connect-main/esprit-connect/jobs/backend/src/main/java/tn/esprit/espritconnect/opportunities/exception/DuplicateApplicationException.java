package tn.esprit.espritconnect.opportunities.exception;

public class DuplicateApplicationException extends RuntimeException {

    public DuplicateApplicationException(Long opportunityId) {
        super("Vous avez déjà postulé à cette offre : opportunityId=" + opportunityId);
    }
}
