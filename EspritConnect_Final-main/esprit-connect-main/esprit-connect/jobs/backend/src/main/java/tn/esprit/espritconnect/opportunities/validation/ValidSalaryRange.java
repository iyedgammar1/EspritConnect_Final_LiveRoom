package tn.esprit.espritconnect.opportunities.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SalaryRangeValidator.class)
public @interface ValidSalaryRange {
    String message() default "Le salaire doit être cohérent avec le type de contrat";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
