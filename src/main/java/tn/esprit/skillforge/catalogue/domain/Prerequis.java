package tn.esprit.skillforge.catalogue.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Arc du graphe des prérequis : « la formation {@code formationId} exige la formation {@code requisId} ».
 * Le graphe doit rester un DAG : la détection de cycle est faite par {@code PrerequisiteGraph}.
 */
@Entity
@Table(name = "prerequis",
        uniqueConstraints = @UniqueConstraint(name = "uk_prerequis_arc", columnNames = {"formation_id", "requis_id"}),
        indexes = {
                @Index(name = "idx_prerequis_formation", columnList = "formation_id"),
                @Index(name = "idx_prerequis_requis", columnList = "requis_id")
        })
public class Prerequis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "formation_id", nullable = false)
    private UUID formationId;

    @Column(name = "requis_id", nullable = false)
    private UUID requisId;

    @Column(nullable = false)
    private boolean obligatoire = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Prerequis() {
        // JPA
    }

    public Prerequis(UUID formationId, UUID requisId, boolean obligatoire) {
        this.formationId = formationId;
        this.requisId = requisId;
        this.obligatoire = obligatoire;
    }

    public UUID getId() { return id; }
    public UUID getFormationId() { return formationId; }
    public UUID getRequisId() { return requisId; }
    public boolean isObligatoire() { return obligatoire; }
    public void setObligatoire(boolean obligatoire) { this.obligatoire = obligatoire; }
    public Instant getCreatedAt() { return createdAt; }
}
