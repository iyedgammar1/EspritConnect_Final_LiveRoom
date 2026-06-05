package tn.esprit.espritconnect.opportunities.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

public class ExpirationDateValidator implements ConstraintValidator<ValidExpirationDate, LocalDateTime> {

    private int minDaysAhead;

    @Override
    public void initialize(ValidExpirationDate ann) {
        this.minDaysAhead = ann.minDaysAhead();
    }

    @Override
    public boolean isValid(LocalDateTime value, ConstraintValidatorContext ctx) {
        if (value == null) return true;
        return value.isAfter(LocalDateTime.now().plusDays(minDaysAhead));
    }
}
