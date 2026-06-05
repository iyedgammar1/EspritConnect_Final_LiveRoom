package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.Company;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Page<Company> findByVerified(Boolean verified, Pageable pageable);

    boolean existsByNameIgnoreCase(String name);
}
