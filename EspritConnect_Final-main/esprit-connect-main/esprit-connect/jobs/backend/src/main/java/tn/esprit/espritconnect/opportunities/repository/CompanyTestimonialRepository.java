package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.CompanyTestimonial;

import java.util.List;

public interface CompanyTestimonialRepository extends JpaRepository<CompanyTestimonial, Long> {
    List<CompanyTestimonial> findByCompanyId(Long companyId);
    List<CompanyTestimonial> findByAlumniId(Long alumniId);
    boolean existsByAlumniIdAndCompanyId(Long alumniId, Long companyId);
}
