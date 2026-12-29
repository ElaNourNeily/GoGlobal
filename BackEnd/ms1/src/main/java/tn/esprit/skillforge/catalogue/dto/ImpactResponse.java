package tn.esprit.skillforge.catalogue.dto;

import tn.esprit.skillforge.catalogue.domain.EtatFormation;
import tn.esprit.skillforge.catalogue.versioning.SnapshotDiff.NiveauImpact;

import java.util.List;
import java.util.UUID;

/** Résultat de GET /api/v1/formations/{id}/impact. */
public record ImpactResponse(
        UUID formationId,
        String titre,
        EtatFormation statut,
        int version,
        Integer versionPubliee,
        int nombreModules,
        int nombreRessources,
        List<Dependant> dependants,
        List<String> changementsDepuisPublication,
        boolean changementStructurel,
        NiveauImpact niveauImpact,
        String recommandation) {

    /** Une formation qui exige (directement ou non) la formation analysée. */
    public record Dependant(UUID formationId, String titre, EtatFormation statut, String lien, Boolean obligatoire) { }
}
