package tn.esprit.espritconnect.opportunities.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunityCreateDTO;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;

import java.math.BigDecimal;

public class SalaryRangeValidator implements ConstraintValidator<ValidSalaryRange, OpportunityCreateDTO> {

    @Override
    public boolean isValid(OpportunityCreateDTO dto, ConstraintValidatorContext ctx) {
        if (dto == null || dto.getSalary() == null) return true;
        BigDecimal salary = dto.getSalary();
        if (salary.compareTo(BigDecimal.ZERO) <= 0) return false;

        ContractType ct = dto.getContractType();
        if (ct == ContractType.STAGE && salary.compareTo(new BigDecimal("3000")) > 0) {
            return false;
        }
        return true;
    }
}
