package tn.esprit.skillforge.catalogue.dto;

import tn.esprit.skillforge.catalogue.domain.EtatFormation;
import tn.esprit.skillforge.catalogue.domain.Formation;
import tn.esprit.skillforge.catalogue.domain.NiveauFormation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FormationResponse(
        UUID id,
        String titre,
        String description,
        NiveauFormation niveau,
        String categorie,
        Integer dureeEstimeeHeures,
        EtatFormation statut,
        int version,
        Integer versionPubliee,
        Instant datePublication,
        Instant createdAt,
        Instant updatedAt,
        int nombreModules,
        List<ModuleResponse> modules) {

    /** @param avecModules true pour le détail (modules + ressources), false pour les listes. */
    public static FormationResponse from(Formation f, boolean avecModules) {
        return new FormationResponse(f.getId(), f.getTitre(), f.getDescription(), f.getNiveau(), f.getCategorie(),
                f.getDureeEstimeeHeures(), f.getStatut(), f.getVersion(), f.getVersionPubliee(), f.getDatePublication(),
                f.getCreatedAt(), f.getUpdatedAt(), f.getModules().size(),
                avecModules ? f.getModules().stream().map(m -> ModuleResponse.from(m, true)).toList() : null);
    }
}
