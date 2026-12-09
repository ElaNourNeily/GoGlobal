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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/** Historique de versionnement : instantané JSON du contenu d'une formation à une version donnée. */
@Entity
@Table(name = "formation_versions",
        uniqueConstraints = @UniqueConstraint(name = "uk_formation_version", columnNames = {"formation_id", "version"}),
        indexes = @Index(name = "idx_fv_formation", columnList = "formation_id"))
public class FormationVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "formation_id", nullable = false)
    private UUID formationId;

    @Column(nullable = false)
    private int version;

    @Column(length = 500)
    private String resume;

    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(nullable = false)
    private String snapshot;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected FormationVersion() {
        // JPA
    }

    public FormationVersion(UUID formationId, int version, String resume, String snapshot) {
        this.formationId = formationId;
        this.version = version;
        this.resume = resume;
        this.snapshot = snapshot;
    }

    public void mettreAJour(String resume, String snapshot) {
        this.resume = resume;
        this.snapshot = snapshot;
    }

    public UUID getId() { return id; }
    public UUID getFormationId() { return formationId; }
    public int getVersion() { return version; }
    public String getResume() { return resume; }
    public String getSnapshot() { return snapshot; }
    public Instant getCreatedAt() { return createdAt; }
}
