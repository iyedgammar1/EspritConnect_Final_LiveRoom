package tn.esprit.espritconnect.opportunities.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.espritconnect.opportunities.entity.OfferTemplate;

import java.util.List;

public interface OfferTemplateRepository extends JpaRepository<OfferTemplate, Long> {
    List<OfferTemplate> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
}
