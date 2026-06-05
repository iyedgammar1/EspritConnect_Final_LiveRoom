package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.espritconnect.auth.entity.User;

import java.time.LocalDateTime;

/** A-M6 : temoignage d'un alumni sur une entreprise. */
@Entity
@Table(name = "company_testimonials",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_testimonial_alumni_company",
        columnNames = {"alumni_id", "company_id"}
    ),
    indexes = @Index(name = "idx_testimonial_company", columnList = "company_id"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CompanyTestimonial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_id", nullable = false)
    private User alumni;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(nullable = false)
    private Integer rating; // 1..5

    @Column(length = 150)
    private String position; // poste occupe par l'alumni

    @Column(name = "years_worked")
    private Integer yearsWorked;

    @Column(columnDefinition = "TEXT")
    private String pros;

    @Column(columnDefinition = "TEXT")
    private String cons;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { this.createdAt = LocalDateTime.now(); }
}
