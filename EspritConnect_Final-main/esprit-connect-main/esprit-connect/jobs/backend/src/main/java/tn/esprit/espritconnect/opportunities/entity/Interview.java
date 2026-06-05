package tn.esprit.espritconnect.opportunities.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** R-M7 : planification d'entretien. Le recruteur propose 1-3 creneaux, le candidat en choisit un. */
@Entity
@Table(name = "interviews",
    indexes = @Index(name = "idx_interview_application", columnList = "application_id"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Interview {

    public enum Status { PROPOSED, CONFIRMED, CANCELLED, DONE }
    public enum Mode { ONLINE, ONSITE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    /** 3 creneaux possibles separes par ';'. Quand confirme, on garde celui choisi dans confirmedSlot. */
    @Column(name = "proposed_slots", length = 200)
    private String proposedSlots;

    @Column(name = "confirmed_slot")
    private LocalDateTime confirmedSlot;

    @Enumerated(EnumType.STRING) @Column(length = 20, nullable = false)
    @Builder.Default
    private Status status = Status.PROPOSED;

    @Enumerated(EnumType.STRING) @Column(length = 20)
    @Builder.Default
    private Mode mode = Mode.ONLINE;

    @Column(length = 255)
    private String locationOrLink;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist protected void onCreate() { this.createdAt = LocalDateTime.now(); }
}
