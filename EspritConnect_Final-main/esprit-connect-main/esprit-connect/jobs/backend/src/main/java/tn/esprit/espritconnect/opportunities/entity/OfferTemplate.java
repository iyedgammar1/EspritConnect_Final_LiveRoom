package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.espritconnect.auth.entity.User;
import tn.esprit.espritconnect.opportunities.entity.enums.ContractType;
import tn.esprit.espritconnect.opportunities.entity.enums.OpportunityType;

import java.time.LocalDateTime;

/** R-M5 : modele d'offre reutilisable (titre + description + type + contrat type-ique). */
@Entity
@Table(name = "offer_templates")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OfferTemplate {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 150)
    private String titleTemplate;

    @Column(columnDefinition = "TEXT")
    private String descriptionTemplate;

    @Enumerated(EnumType.STRING) @Column(length = 30)
    private OpportunityType type;

    @Enumerated(EnumType.STRING) @Column(length = 30)
    private ContractType contractType;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist protected void onCreate() { this.createdAt = LocalDateTime.now(); }
}
