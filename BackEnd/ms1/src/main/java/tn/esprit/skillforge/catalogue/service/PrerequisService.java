package tn.esprit.skillforge.catalogue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.skillforge.catalogue.domain.EtatFormation;
import tn.esprit.skillforge.catalogue.domain.Formation;
import tn.esprit.skillforge.catalogue.domain.Prerequis;
import tn.esprit.skillforge.catalogue.dto.CyclesResponse;
import tn.esprit.skillforge.catalogue.dto.PrerequisCreateRequest;
import tn.esprit.skillforge.catalogue.dto.PrerequisResponse;
import tn.esprit.skillforge.catalogue.exception.BadRequestException;
import tn.esprit.skillforge.catalogue.exception.ConflictException;
import tn.esprit.skillforge.catalogue.exception.ResourceNotFoundException;
import tn.esprit.skillforge.catalogue.graph.PrerequisiteGraph;
import tn.esprit.skillforge.catalogue.repository.FormationRepository;
import tn.esprit.skillforge.catalogue.repository.PrerequisRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class PrerequisService {

    private final PrerequisRepository prerequis;
    private final FormationRepository formations;
    private final VersioningService versioning;

    public PrerequisService(PrerequisRepository prerequis, FormationRepository formations, VersioningService versioning) {
        this.prerequis = prerequis;
        this.formations = formations;
        this.versioning = versioning;
    }

    /** Ajoute un prérequis après avoir vérifié que le graphe reste acyclique. */
    public PrerequisResponse creer(PrerequisCreateRequest request) {
        UUID formationId = request.formationId();
        UUID requisId = request.requisId();
        if (formationId.equals(requisId)) {
            throw new BadRequestException("Une formation ne peut pas être son propre prérequis.");
        }
        Formation formation = formations.findById(formationId)
                .orElseThrow(() -> ResourceNotFoundException.of("Formation", formationId));
        Formation requise = formations.findById(requisId)
                .orElseThrow(() -> ResourceNotFoundException.of("Formation prérequise", requisId));
        formation.assertModifiable();
        if (requise.getStatut() == EtatFormation.ARCHIVEE) {
            throw new ConflictException("La formation « " + requise.getTitre() + " » est archivée : elle ne peut pas servir de prérequis.");
        }
        if (prerequis.existsByFormationIdAndRequisId(formationId, requisId)) {
            throw new ConflictException("Ce prérequis existe déjà.");
        }

        boolean obligatoire = request.obligatoire() == null || request.obligatoire();
        if (obligatoire && formation.getStatut() == EtatFormation.PUBLIEE && requise.getStatut() != EtatFormation.PUBLIEE) {
            throw new ConflictException("La formation « " + formation.getTitre() + " » est publiée : son prérequis obligatoire « "
                    + requise.getTitre() + " » doit l'être aussi.");
        }

        // Détection de cycle AVANT l'écriture (Prerequis.detecterCycle() du diagramme UML)
        PrerequisiteGraph graph = buildGraph();
        if (graph.wouldCreateCycle(formationId, requisId)) {
            throw new ConflictException("Cycle de prérequis refusé : " + decrireCycle(graph, formation, requise));
        }

        Prerequis saved = prerequis.save(new Prerequis(formationId, requisId, obligatoire));
        versioning.apresModification(formation, "Prérequis ajouté : « " + requise.getTitre() + " »");
        return PrerequisResponse.from(saved, requise.getTitre());
    }

    @Transactional(readOnly = true)
    public List<PrerequisResponse> lister(UUID formationId) {
        List<Prerequis> list = formationId == null ? prerequis.findAll() : prerequis.findByFormationId(formationId);
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PrerequisResponse consulter(UUID id) {
        return toResponse(prerequis.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Prérequis", id)));
    }

    public void supprimer(UUID id) {
        Prerequis p = prerequis.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Prérequis", id));
        Formation formation = formations.findById(p.getFormationId())
                .orElseThrow(() -> ResourceNotFoundException.of("Formation", p.getFormationId()));
        formation.assertModifiable();
        String titreRequis = titre(p.getRequisId());
        prerequis.delete(p);
        prerequis.flush();
        versioning.apresModification(formation, "Prérequis retiré : « " + titreRequis + " »");
    }

    /** Contrôle d'intégrité global du graphe (utile en audit). */
    @Transactional(readOnly = true)
    public CyclesResponse verifierGraphe() {
        PrerequisiteGraph graph = buildGraph();
        return graph.findCycle()
                .map(ids -> new CyclesResponse(false, ids.stream().map(this::titre).toList()))
                .orElse(new CyclesResponse(true, List.of()));
    }

    public PrerequisiteGraph buildGraph() {
        return PrerequisiteGraph.of(prerequis.findAll().stream()
                .map(p -> new PrerequisiteGraph.Edge(p.getFormationId(), p.getRequisId()))
                .toList());
    }

    private String decrireCycle(PrerequisiteGraph graph, Formation formation, Formation requise) {
        // le cycle créé = formation → requise ⇒ … ⇒ formation
        List<UUID> retour = graph.findPath(requise.getId(), formation.getId()).orElse(List.of(requise.getId(), formation.getId()));
        String chemin = retour.stream().map(this::titre).map(t -> "« " + t + " »").collect(Collectors.joining(" → "));
        return "« " + formation.getTitre() + " » → " + chemin;
    }

    private PrerequisResponse toResponse(Prerequis p) {
        return PrerequisResponse.from(p, titre(p.getRequisId()));
    }

    private String titre(UUID formationId) {
        return formations.findById(formationId).map(Formation::getTitre).orElse("(supprimée)");
    }
}
