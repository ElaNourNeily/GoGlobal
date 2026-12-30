package com.skillforge.competitions.entities;

import com.skillforge.competitions.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "competitions")
@Getter
@Setter
@NoArgsConstructor
public class Competition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormatCompetition format;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EtatCompetition statut = EtatCompetition.BROUILLON;

    @Column(nullable = false)
    private LocalDateTime dateDebut;

    @Column(nullable = false)
    private LocalDateTime dateFin;

    @Column(nullable = false)
    private Integer capaciteMax;

    @Column(nullable = false)
    private Integer nombreManches = 0;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal penaliteParHeure = BigDecimal.valueOf(5);

    @OneToMany(mappedBy = "competition", fetch = FetchType.LAZY)
    private List<Defi> defis = new ArrayList<>();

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