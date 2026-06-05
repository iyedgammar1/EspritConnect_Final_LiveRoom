package tn.esprit.gestionfoyer.Entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Entity
@Table(name = "evenement")
public class Evenement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long idEvenement;

    @Column(nullable = false)
    String name;

    String location;
    String linkUrl;
    String eventExternalId;

    @Column(columnDefinition = "LONGTEXT")
    String imageUrl;  // stores base64 image OR a URL

    @Column(nullable = false)
    LocalDateTime startDate;

    @Column(nullable = false)
    LocalDateTime endDate;

    @Column(length = 8000)
    String description;

    String registrationOption;
    Integer maxParticipants;
    boolean inviteAudience = false;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    EventApprovalStatus approvalStatus;

    Long creatorUserId;

    @Column(length = 140)
    String creatorEmail;

    @Column(length = 160)
    String creatorFullName;

    @Column(length = 40)
    String creatorRole;

    Long approvedByUserId;
    LocalDateTime submittedAt;
    LocalDateTime approvedAt;

    @JsonIgnore
    @OneToMany(mappedBy = "evenement", cascade = CascadeType.ALL, orphanRemoval = true)
    List<Inscription> inscriptions;

    @PrePersist
    void onCreate() {
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }
}
