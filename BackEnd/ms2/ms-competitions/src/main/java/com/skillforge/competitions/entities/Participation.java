package com.skillforge.competitions.entities;

import com.skillforge.competitions.enums.EtatParticipation;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "participations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_defi_user",
                        columnNames = {"defi_id", "user_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_participation_user",
                        columnList = "user_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Participation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identifiant externe de l'utilisateur (fourni par le client)
    @Column(name = "user_id", nullable = false)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EtatParticipation statut = EtatParticipation.INSCRITE;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal score = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal penalite = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal scoreFinal = BigDecimal.ZERO;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateInscription;

    private LocalDateTime dateDebut;

    private LocalDateTime dateSoumission;

    // Exprime en secondes
    private Long tempsRealisation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "defi_id", nullable = false)
    private Defi defi;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;

        if (dateInscription == null) {
            dateInscription = createdAt;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
