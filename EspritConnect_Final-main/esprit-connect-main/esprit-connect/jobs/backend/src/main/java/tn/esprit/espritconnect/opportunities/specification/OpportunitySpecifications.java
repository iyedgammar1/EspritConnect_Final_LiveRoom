package tn.esprit.espritconnect.opportunities.specification;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import tn.esprit.espritconnect.opportunities.dto.request.OpportunitySearchDTO;
import tn.esprit.espritconnect.opportunities.entity.Opportunity;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityStatus;

import java.util.ArrayList;
import java.util.List;

public class OpportunitySpecifications {

    private OpportunitySpecifications() {}

    public static Specification<Opportunity> matches(OpportunitySearchDTO c) {
        return (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("status"), OpportunityStatus.OPEN));
            ps.add(cb.isTrue(root.get("company").get("verified")));

            if (c.getKeyword() != null && !c.getKeyword().isBlank()) {
                String like = "%" + c.getKeyword().toLowerCase() + "%";
                ps.add(cb.or(
                    cb.like(cb.lower(root.get("title")), like),
                    cb.like(cb.lower(root.get("description")), like)
                ));
            }
            if (c.getType() != null)         ps.add(cb.equal(root.get("type"), c.getType()));
            if (c.getContractType() != null) ps.add(cb.equal(root.get("contractType"), c.getContractType()));
            if (c.getLocation() != null)     ps.add(cb.like(cb.lower(root.get("location")),
                                                            "%" + c.getLocation().toLowerCase() + "%"));
            if (c.getCompanyId() != null)    ps.add(cb.equal(root.get("company").get("id"), c.getCompanyId()));
            if (c.getCategoryId() != null)   ps.add(cb.equal(root.get("category").get("id"), c.getCategoryId()));
            if (c.getMinSalary() != null)    ps.add(cb.greaterThanOrEqualTo(root.get("salary"), c.getMinSalary()));
            if (c.getMaxSalary() != null)    ps.add(cb.lessThanOrEqualTo(root.get("salary"), c.getMaxSalary()));

            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
