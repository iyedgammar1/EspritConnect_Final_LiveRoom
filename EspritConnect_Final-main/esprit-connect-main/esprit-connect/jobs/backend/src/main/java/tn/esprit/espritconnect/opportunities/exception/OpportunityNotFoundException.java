package tn.esprit.espritconnect.opportunities.exception;

public class OpportunityNotFoundException extends RuntimeException {

    public OpportunityNotFoundException(Long id) {
        super("Opportunité introuvable : id=" + id);
    }
}
