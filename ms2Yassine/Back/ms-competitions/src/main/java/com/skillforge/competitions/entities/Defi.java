package com.skillforge.competitions.entities;

import com.skillforge.competitions.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "defis",
        indexes = {
                @Index(
                        name = "idx_defi_competition_manche",
                        columnList = "competition_id, manche"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Defi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(length = 2000)
    private String description;

    // Reference externe vers MS4
    private String evaluationRef;

    @Column(nullable = false)
    private Integer pointsMax;

    private Integer manche;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulte difficulte;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EtatDefi statut = EtatDefi.BROUILLON;

    @Column(nullable = false)
    private LocalDateTime dateDebut;

    @Column(nullable = false)
    private LocalDateTime dateLimite;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competition_id", nullable = false)
    private Competition competition;

    @OneToMany(mappedBy = "defi", fetch = FetchType.LAZY)
    private List<Participation> participations = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Version
    private Long version;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}