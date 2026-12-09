package tn.esprit.skillforge.catalogue.service;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.skillforge.catalogue.domain.EtatFormation;
import tn.esprit.skillforge.catalogue.domain.Formation;
import tn.esprit.skillforge.catalogue.domain.NiveauFormation;
import tn.esprit.skillforge.catalogue.domain.Prerequis;
import tn.esprit.skillforge.catalogue.dto.FormationCreateRequest;
import tn.esprit.skillforge.catalogue.dto.FormationResponse;
import tn.esprit.skillforge.catalogue.dto.FormationUpdateRequest;
import tn.esprit.skillforge.catalogue.dto.ImpactResponse;
import tn.esprit.skillforge.catalogue.dto.ModuleResponse;
import tn.esprit.skillforge.catalogue.dto.PageResponse;
import tn.esprit.skillforge.catalogue.dto.ParcoursResponse;
import tn.esprit.skillforge.catalogue.dto.ReorderModulesRequest;
import tn.esprit.skillforge.catalogue.dto.StatutFormationResponse;
import tn.esprit.skillforge.catalogue.dto.VersionResponse;
import tn.esprit.skillforge.catalogue.exception.ConflictException;
import tn.esprit.skillforge.catalogue.exception.ResourceNotFoundException;
import tn.esprit.skillforge.catalogue.graph.PrerequisiteGraph;
import tn.esprit.skillforge.catalogue.messaging.FormationPublishedEvent;
import tn.esprit.skillforge.catalogue.repository.FormationRepository;
import tn.esprit.skillforge.catalogue.repository.PrerequisRepository;
import tn.esprit.skillforge.catalogue.versioning.FormationSnapshot;
import tn.esprit.skillforge.catalogue.versioning.SnapshotDiff;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Cas d'usage autour de l'agrégat Formation (CRUD, publication, impact, parcours). */
@Service
@Transactional
public class FormationService {

    private final FormationRepository formations;
    private final PrerequisRepository prerequis;
    private final PrerequisService prerequisService;
    private final VersioningService versioning;
    private final OutboxService outbox;

    public FormationService(FormationRepository formations, PrerequisRepository prerequis,
                            PrerequisService prerequisService, VersioningService versioning, OutboxService outbox) {
        this.formations = formations;
        this.prerequis = prerequis;
        this.prerequisService = prerequisService;
        this.versioning = versioning;
        this.outbox = outbox;
    }

    // ------------------------------------------------------------------ CRUD

    public FormationResponse creer(FormationCreateRequest r) {
        Formation f = new Formation(r.titre().trim(), r.description(), r.niveau(), r.categorie(), r.dureeEstimeeHeures());
        return FormationResponse.from(formations.saveAndFlush(f), true);
    }

    @Transactional(readOnly = true)
    public PageResponse<FormationResponse> lister(EtatFormation statut, String q, String categorie, NiveauFormation niveau,
                                                  boolean voitLesBrouillons, Pageable pageable) {
        // Un étudiant ne voit que le catalogue publié ; un enseignant voit aussi brouillons et archives.
        EtatFormation filtreStatut = voitLesBrouillons ? statut : EtatFormation.PUBLIEE;
        Specification<Formation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filtreStatut != null) {
                predicates.add(cb.equal(root.get("statut"), filtreStatut));
            }
            if (q != null && !q.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("titre")), "%" + q.trim().toLowerCase() + "%"));
            }
            if (categorie != null && !categorie.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("categorie")), categorie.trim().toLowerCase()));
            }
            if (niveau != null) {
                predicates.add(cb.equal(root.get("niveau"), niveau));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Formation> page = formations.findAll(spec, pageable);
        return PageResponse.of(page, f -> FormationResponse.from(f, false));
    }

    @Transactional(readOnly = true)
    public FormationResponse consulter(UUID id, boolean voitLesBrouillons) {
        return FormationResponse.from(chargerVisible(id, voitLesBrouillons), true);
    }

    public FormationResponse modifier(UUID id, FormationUpdateRequest r) {
        Formation f = charger(id);
        f.assertModifiable();
        List<String> champs = new ArrayList<>();
        if (r.titre() != null) {
            f.setTitre(r.titre().trim());
            champs.add("titre");
        }
        if (r.description() != null) {
            f.setDescription(r.description());
            champs.add("description");
        }
        if (r.niveau() != null) {
            f.setNiveau(r.niveau());
            champs.add("niveau");
        }
        if (r.categorie() != null) {
            f.setCategorie(r.categorie());
            champs.add("catégorie");
        }
        if (r.dureeEstimeeHeures() != null) {
            f.setDureeEstimeeHeures(r.dureeEstimeeHeures());
            champs.add("durée");
        }
        if (!champs.isEmpty()) {
            versioning.apresModification(f, "Formation modifiée (" + String.join(", ", champs) + ")");
        }
        formations.flush();
        return FormationResponse.from(f, true);
    }

    /** Seul un brouillon peut être supprimé ; une formation diffusée s'archive (les autres services la référencent). */
    public void supprimer(UUID id) {
        Formation f = charger(id);
        if (f.getStatut() != EtatFormation.BROUILLON) {
            throw new ConflictException("Seul un brouillon peut être supprimé : archivez la formation « " + f.getTitre() + " » à la place.");
        }
        prerequis.deleteAllInvolving(id);
        versioning.supprimerHistorique(id);
        formations.delete(f);
    }

    // ------------------------------------------------------------------ cycle de vie

    /**
     * Publie la formation (ou une nouvelle version) et enregistre l'événement FormationPublished dans l'outbox.
     * Contrôles : contenu complet, graphe acyclique, prérequis obligatoires déjà publiés.
     */
    public FormationResponse publier(UUID id) {
        Formation f = charger(id);
        f.assertModifiable();

        PrerequisiteGraph graph = prerequisService.buildGraph();
        if (graph.findCycle().isPresent()) {
            throw new ConflictException("Publication impossible : le graphe des prérequis contient un cycle.");
        }
        List<Prerequis> exigences = prerequis.findByFormationId(id);
        List<String> nonPubliees = new ArrayList<>();
        List<UUID> obligatoires = new ArrayList<>();
        for (Prerequis p : exigences) {
            if (!p.isObligatoire()) {
                continue;
            }
            obligatoires.add(p.getRequisId());
            Formation requise = formations.findById(p.getRequisId()).orElse(null);
            if (requise == null || requise.getStatut() != EtatFormation.PUBLIEE) {
                nonPubliees.add(requise == null ? p.getRequisId().toString() : requise.getTitre());
            }
        }
        if (!nonPubliees.isEmpty()) {
            throw new ConflictException("Publication impossible : prérequis obligatoires non publiés : " + String.join(", ", nonPubliees) + ".");
        }

        f.publier();
        versioning.enregistrer(f, "Publication de la version " + f.getVersion());
        outbox.enregistrer(new FormationPublishedEvent(UUID.randomUUID(), FormationPublishedEvent.TYPE,
                FormationPublishedEvent.EVENT_VERSION, Instant.now(), f.getId(), f.getTitre(), f.getCategorie(),
                f.getNiveau() == null ? null : f.getNiveau().name(), f.getVersion(), f.getModules().size(), obligatoires));
        formations.flush();
        return FormationResponse.from(f, true);
    }

    public FormationResponse archiver(UUID id) {
        Formation f = charger(id);
        f.archiver();
        formations.flush();
        return FormationResponse.from(f, false);
    }

    // ------------------------------------------------------------------ modules (vue de la formation)

    @Transactional(readOnly = true)
    public List<ModuleResponse> modules(UUID id, boolean voitLesBrouillons) {
        return chargerVisible(id, voitLesBrouillons).getModules().stream().map(m -> ModuleResponse.from(m, true)).toList();
    }

    public List<ModuleResponse> reordonner(UUID id, ReorderModulesRequest r) {
        Formation f = charger(id);
        f.assertModifiable();
        f.reordonnerModules(r.moduleIds());
        versioning.apresModification(f, "Modules réordonnés");
        return f.getModules().stream().map(m -> ModuleResponse.from(m, true)).toList();
    }

    // ------------------------------------------------------------------ versionnement & impact

    @Transactional(readOnly = true)
    public List<VersionResponse> historique(UUID id) {
        charger(id);
        return versioning.historique(id).stream().map(VersionResponse::from).toList();
    }

    /**
     * Analyse d'impact : qui dépend de cette formation (graphe des prérequis) et qu'est-ce qui a changé depuis
     * la dernière publication (comparaison d'instantanés).
     */
    @Transactional(readOnly = true)
    public ImpactResponse impact(UUID id) {
        Formation f = charger(id);
        PrerequisiteGraph graph = prerequisService.buildGraph();
        Set<UUID> directs = graph.directDependents(id);
        Set<UUID> tous = graph.allDependents(id);

        Map<UUID, Formation> dependantsParId = formations.findAllById(tous).stream()
                .collect(Collectors.toMap(Formation::getId, Function.identity()));
        Map<UUID, Boolean> obligatoireParDirect = prerequis.findByRequisId(id).stream()
                .collect(Collectors.toMap(Prerequis::getFormationId, Prerequis::isObligatoire, (a, b) -> a));

        List<ImpactResponse.Dependant> dependants = tous.stream()
                .map(dependantsParId::get)
                .filter(d -> d != null)
                .sorted(Comparator.comparing(Formation::getTitre, String.CASE_INSENSITIVE_ORDER))
                .map(d -> new ImpactResponse.Dependant(d.getId(), d.getTitre(), d.getStatut(),
                        directs.contains(d.getId()) ? "DIRECT" : "INDIRECT",
                        directs.contains(d.getId()) ? obligatoireParDirect.get(d.getId()) : null))
                .toList();
        int publies = (int) dependants.stream().filter(d -> d.statut() == EtatFormation.PUBLIEE).count();

        List<String> changements = new ArrayList<>();
        boolean structurel = false;
        if (f.getVersionPubliee() == null) {
            changements.add("Formation jamais publiée : aucun consommateur externe (MS3, MS6) n'est concerné.");
        } else {
            FormationSnapshot actuel = versioning.snapshotOf(f);
            FormationSnapshot publie = versioning.instantane(id, f.getVersionPubliee()).orElse(null);
            if (publie == null) {
                changements.add("Instantané de la version publiée " + f.getVersionPubliee() + " introuvable.");
            } else {
                SnapshotDiff.Result diff = SnapshotDiff.compare(publie, actuel);
                changements.addAll(diff.changements());
                structurel = diff.structurel();
                if (diff.aucunChangement()) {
                    changements.add("Aucun changement depuis la publication de la version " + f.getVersionPubliee() + ".");
                }
            }
        }

        SnapshotDiff.NiveauImpact niveau = SnapshotDiff.niveau(publies, structurel);
        int nbRessources = f.getModules().stream().mapToInt(m -> m.getRessources().size()).sum();
        return new ImpactResponse(f.getId(), f.getTitre(), f.getStatut(), f.getVersion(), f.getVersionPubliee(),
                f.getModules().size(), nbRessources, dependants, changements, structurel, niveau,
                recommandation(f, niveau, publies));
    }

    private String recommandation(Formation f, SnapshotDiff.NiveauImpact niveau, int publies) {
        boolean aRepublier = f.getStatut() == EtatFormation.PUBLIEE && f.getVersionPubliee() != null
                && f.getVersion() > f.getVersionPubliee();
        if (aRepublier) {
            return "Des modifications ne sont pas encore diffusées : republiez la formation (POST /publication) pour informer MS3 et MS6"
                    + (publies > 0 ? " ; " + publies + " formation(s) publiée(s) en dépendent." : ".");
        }
        return switch (niveau) {
            case ELEVE -> "Impact élevé : prévenir les responsables des formations dépendantes avant toute évolution.";
            case MOYEN -> "Impact moyen : vérifier les formations dépendantes.";
            case FAIBLE -> "Impact faible : aucune formation publiée ne dépend de ce contenu.";
        };
    }

    // ------------------------------------------------------------------ parcours recommandé

    @Transactional(readOnly = true)
    public ParcoursResponse parcours(UUID id, boolean voitLesBrouillons) {
        chargerVisible(id, voitLesBrouillons);
        PrerequisiteGraph graph = prerequisService.buildGraph();
        List<UUID> ordre;
        try {
            ordre = graph.learningPath(id);
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        Map<UUID, Formation> parId = formations.findAllById(ordre).stream()
                .collect(Collectors.toMap(Formation::getId, Function.identity()));
        List<ParcoursResponse.Etape> etapes = new ArrayList<>();
        int position = 1;
        for (UUID fid : ordre) {
            Formation f = parId.get(fid);
            if (f != null) {
                etapes.add(new ParcoursResponse.Etape(position++, f.getId(), f.getTitre(), f.getStatut()));
            }
        }
        return new ParcoursResponse(id, etapes);
    }

    // ------------------------------------------------------------------ contrat interne (MS3 / MS6)

    @Transactional(readOnly = true)
    public StatutFormationResponse statut(UUID id) {
        Formation f = charger(id);
        return new StatutFormationResponse(f.getId(), f.getTitre(), f.getStatut(), f.getVersion(),
                f.getStatut() == EtatFormation.PUBLIEE);
    }

    // ------------------------------------------------------------------ interne

    private Formation charger(UUID id) {
        return formations.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Formation", id));
    }

    /** Un utilisateur sans droit d'édition ne « voit » pas les brouillons ni les archives (404). */
    private Formation chargerVisible(UUID id, boolean voitLesBrouillons) {
        Formation f = charger(id);
        if (!voitLesBrouillons && f.getStatut() != EtatFormation.PUBLIEE) {
            throw ResourceNotFoundException.of("Formation", id);
        }
        return f;
    }
}
