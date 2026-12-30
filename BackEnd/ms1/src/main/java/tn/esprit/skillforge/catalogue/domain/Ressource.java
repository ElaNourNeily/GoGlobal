package tn.esprit.skillforge.catalogue.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Ressource pédagogique d'un module (vidéo, PDF, lien, quiz...). */
@Entity
@Table(name = "ressources", indexes = @Index(name = "idx_ressource_module", columnList = "module_id"))
public class Ressource {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private Module module;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeRessource type;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(nullable = false, length = 1000)
    private String url;

    private Integer dureeMinutes;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    protected Ressource() {
        // JPA
    }

    public Ressource(TypeRessource type, String titre, String url, Integer dureeMinutes) {
        this.type = type;
        this.titre = titre;
        this.url = url;
        this.dureeMinutes = dureeMinutes;
    }

    /** Remplace le contenu de la ressource (UML : remplacer()). Les valeurs nulles sont conservées. */
    public void remplacer(TypeRessource nouveauType, String nouveauTitre, String nouvelleUrl) {
        if (nouveauType != null) {
            this.type = nouveauType;
        }
        if (nouveauTitre != null) {
            this.titre = nouveauTitre;
        }
        this.url = nouvelleUrl;
    }

    public UUID getId() { return id; }
    public Module getModule() { return module; }
    public void setModule(Module module) { this.module = module; }
    public TypeRessource getType() { return type; }
    public void setType(TypeRessource type) { this.type = type; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public Integer getDureeMinutes() { return dureeMinutes; }
    public void setDureeMinutes(Integer dureeMinutes) { this.dureeMinutes = dureeMinutes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
