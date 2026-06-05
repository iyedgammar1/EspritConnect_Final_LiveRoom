package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "opportunity_categories")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OpportunityCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 255)
    private String description;
}
