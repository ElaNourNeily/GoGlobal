package tn.esprit.skillforge.catalogue.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import tn.esprit.skillforge.catalogue.exception.ConflictException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Agrégat racine du catalogue : une formation contient des modules, qui contiennent des ressources.
 * <p>
 * {@code version} est la version de CONTENU (versionnement pédagogique) : elle est incrémentée à chaque
 * modification d'une formation déjà publiée. {@code versionPubliee} est la dernière version diffusée aux
 * autres services (événement FormationPublished).
 */
@Entity
@Table(name = "formations", indexes = {
        @Index(name = "idx_formation_statut", columnList = "statut"),
        @Index(name = "idx_formation_categorie", columnList = "categorie")
})
public class Formation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private NiveauFormation niveau;

    @Column(length = 100)
    private String categorie;

    private Integer dureeEstimeeHeures;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EtatFormation statut = EtatFormation.BROUILLON;

    @Column(nullable = false)
    private int version = 1;

    private Integer versionPubliee;

    private Instant datePublication;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    /** Verrou optimiste (protège contre deux enseignants qui modifient la même formation). */
    @jakarta.persistence.Version
    private Long verrou;

    @OneToMany(mappedBy = "formation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    @BatchSize(size = 50)
    private List<Module> modules = new ArrayList<>();

    protected Formation() {
        // JPA
    }

    public Formation(String titre, String description, NiveauFormation niveau, String categorie,
                     Integer dureeEstimeeHeures) {
        this.titre = titre;
        this.description = description;
        this.niveau = niveau;
        this.categorie = categorie;
        this.dureeEstimeeHeures = dureeEstimeeHeures;
    }

    // ------------------------------------------------------------------ règles métier

    /** Une formation archivée est figée. */
    public void assertModifiable() {
        if (statut == EtatFormation.ARCHIVEE) {
            throw new ConflictException("La formation « " + titre + " » est archivée et ne peut plus être modifiée.");
        }
    }

    /** Incrémente la version de contenu si la formation est déjà diffusée. @return true si la version a changé. */
    public boolean incrementerVersionSiPubliee() {
        if (statut == EtatFormation.PUBLIEE) {
            version++;
            return true;
        }
        return false;
    }

    /**
     * Vérifie que le contenu est publiable : au moins un module, et au moins une ressource par module.
     */
    public void assertContenuPubliable() {
        if (modules.isEmpty()) {
            throw new ConflictException("Publication impossible : la formation ne contient aucun module.");
        }
        List<String> vides = modules.stream()
                .filter(m -> m.getRessources().isEmpty())
                .map(Module::getTitre)
                .toList();
        if (!vides.isEmpty()) {
            throw new ConflictException("Publication impossible : modules sans ressource : " + String.join(", ", vides) + ".");
        }
    }

    /**
     * Publie la formation (ou republie une nouvelle version d'une formation déjà publiée).
     * Les contrôles qui dépendent d'autres agrégats (prérequis) sont faits par le service.
     */
    public void publier() {
        assertModifiable();
        if (statut == EtatFormation.PUBLIEE && versionPubliee != null && versionPubliee == version) {
            throw new ConflictException("La version " + version + " de la formation est déjà publiée : aucune modification à diffuser.");
        }
        assertContenuPubliable();
        statut = EtatFormation.PUBLIEE;
        versionPubliee = version;
        datePublication = Instant.now();
    }

    public void archiver() {
        if (statut == EtatFormation.ARCHIVEE) {
            throw new ConflictException("La formation est déjà archivée.");
        }
        statut = EtatFormation.ARCHIVEE;
    }

    // ------------------------------------------------------------------ gestion de l'ordre des modules

    /** Insère le module à la position souhaitée (1-based) ; {@code null} = à la fin. */
    public void ajouterModule(Module module, Integer ordreSouhaite) {
        int index = ordreSouhaite == null ? modules.size() : borner(ordreSouhaite - 1);
        modules.add(index, module);
        module.setFormation(this);
        renumeroter();
    }

    public void deplacerModule(Module module, int ordreSouhaite) {
        modules.remove(module);
        modules.add(borner(ordreSouhaite - 1), module);
        renumeroter();
    }

    public void retirerModule(Module module) {
        modules.remove(module);
        renumeroter();
    }

    /** Réordonne tous les modules : la liste doit contenir exactement les identifiants des modules existants. */
    public void reordonnerModules(List<UUID> idsDansLOrdre) {
        Map<UUID, Module> parId = modules.stream().collect(Collectors.toMap(Module::getId, Function.identity()));
        Set<UUID> demandes = new HashSet<>(idsDansLOrdre);
        if (idsDansLOrdre.size() != modules.size() || demandes.size() != modules.size() || !parId.keySet().equals(demandes)) {
            throw new ConflictException("La liste doit contenir exactement une fois chaque module de la formation (" + modules.size() + " attendus).");
        }
        List<Module> nouvelOrdre = new ArrayList<>();
        for (UUID id : idsDansLOrdre) {
            nouvelOrdre.add(parId.get(id));
        }
        modules.clear();
        modules.addAll(nouvelOrdre);
        renumeroter();
    }

    private int borner(int index) {
        return Math.max(0, Math.min(index, modules.size()));
    }

    private void renumeroter() {
        for (int i = 0; i < modules.size(); i++) {
            modules.get(i).setOrdre(i + 1);
        }
    }

    // ------------------------------------------------------------------ accesseurs

    public UUID getId() { return id; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public NiveauFormation getNiveau() { return niveau; }
    public void setNiveau(NiveauFormation niveau) { this.niveau = niveau; }
    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }
    public Integer getDureeEstimeeHeures() { return dureeEstimeeHeures; }
    public void setDureeEstimeeHeures(Integer dureeEstimeeHeures) { this.dureeEstimeeHeures = dureeEstimeeHeures; }
    public EtatFormation getStatut() { return statut; }
    public int getVersion() { return version; }
    public Integer getVersionPubliee() { return versionPubliee; }
    public Instant getDatePublication() { return datePublication; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<Module> getModules() { return modules; }
}
