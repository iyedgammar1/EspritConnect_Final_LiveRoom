package tn.esprit.espritconnect.opportunities.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ExpirationDateValidator.class)
public @interface ValidExpirationDate {
    String message() default "La date d'expiration doit être au moins 7 jours dans le futur";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
    int minDaysAhead() default 7;
}
