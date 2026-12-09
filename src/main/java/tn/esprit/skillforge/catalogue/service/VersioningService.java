package tn.esprit.skillforge.catalogue.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.skillforge.catalogue.domain.Formation;
import tn.esprit.skillforge.catalogue.domain.FormationVersion;
import tn.esprit.skillforge.catalogue.domain.Prerequis;
import tn.esprit.skillforge.catalogue.repository.FormationRepository;
import tn.esprit.skillforge.catalogue.repository.FormationVersionRepository;
import tn.esprit.skillforge.catalogue.repository.PrerequisRepository;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.ModuleSnapshot;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.PrerequisSnapshot;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot.RessourceSnapshot;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Versionnement du contenu : instantanés JSON à chaque publication et à chaque modification d'une formation publiée. */
@Service
@Transactional
public class VersioningService {

    private final FormationVersionRepository versions;
    private final PrerequisRepository prerequis;
    private final FormationRepository formations;
    private final ObjectMapper objectMapper;

    public VersioningService(FormationVersionRepository versions, PrerequisRepository prerequis,
                             FormationRepository formations, ObjectMapper objectMapper) {
        this.versions = versions;
        this.prerequis = prerequis;
        this.formations = formations;
        this.objectMapper = objectMapper;
    }

    /** Construit l'instantané du contenu actuel (modules, ressources, prérequis). */
    @Transactional(readOnly = true)
    public FormationSnapshot snapshotOf(Formation f) {
        List<ModuleSnapshot> modules = f.getModules().stream()
                .map(m -> new ModuleSnapshot(m.getId(), m.getTitre(), m.getDescription(), m.getOrdre(),
                        m.getRessources().stream()
                                .map(r -> new RessourceSnapshot(r.getId(), r.getType(), r.getTitre(), r.getUrl()))
                                .toList()))
                .toList();
        List<PrerequisSnapshot> reqs = prerequis.findByFormationId(f.getId()).stream()
                .sorted(java.util.Comparator.comparing(Prerequis::getRequisId))
                .map(p -> new PrerequisSnapshot(p.getRequisId(), titreDe(p.getRequisId()), p.isObligatoire()))
                .toList();
        return new FormationSnapshot(f.getTitre(), f.getDescription(),
                f.getNiveau() == null ? null : f.getNiveau().name(), f.getCategorie(), f.getDureeEstimeeHeures(),
                modules, reqs);
    }

    /** Enregistre (ou met à jour) l'instantané de la version courante de la formation. */
    public void enregistrer(Formation f, String resume) {
        String json = toJson(snapshotOf(f));
        FormationVersion v = versions.findByFormationIdAndVersion(f.getId(), f.getVersion()).orElse(null);
        if (v == null) {
            versions.save(new FormationVersion(f.getId(), f.getVersion(), resume, json));
        } else {
            v.mettreAJour(resume, json);
        }
    }

    /**
     * À appeler après toute modification de contenu : si la formation est déjà publiée, la version est incrémentée
     * et un nouvel instantané est enregistré.
     */
    public void apresModification(Formation f, String resume) {
        if (f.incrementerVersionSiPubliee()) {
            enregistrer(f, resume);
        }
    }

    @Transactional(readOnly = true)
    public Optional<FormationSnapshot> instantane(UUID formationId, int version) {
        return versions.findByFormationIdAndVersion(formationId, version).map(v -> fromJson(v.getSnapshot()));
    }

    @Transactional(readOnly = true)
    public List<FormationVersion> historique(UUID formationId) {
        return versions.findByFormationIdOrderByVersionDesc(formationId);
    }

    public void supprimerHistorique(UUID formationId) {
        versions.deleteAllByFormation(formationId);
    }

    private String titreDe(UUID formationId) {
        return formations.findById(formationId).map(Formation::getTitre).orElse("(supprimée)");
    }

    private String toJson(FormationSnapshot snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation de l'instantané impossible", e);
        }
    }

    private FormationSnapshot fromJson(String json) {
        try {
            return objectMapper.readValue(json, FormationSnapshot.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Instantané illisible", e);
        }
    }
}
