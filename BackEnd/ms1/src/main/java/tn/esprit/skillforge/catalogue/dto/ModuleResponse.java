package tn.esprit.skillforge.catalogue.dto;

import tn.esprit.skillforge.catalogue.domain.Module;

import java.util.List;
import java.util.UUID;

public record ModuleResponse(
        UUID id,
        UUID formationId,
        String titre,
        String description,
        int ordre,
        List<RessourceResponse> ressources) {

    /** Avec la liste des ressources (null dans les listes allégées). */
    public static ModuleResponse from(Module m, boolean avecRessources) {
        return new ModuleResponse(m.getId(), m.getFormation().getId(), m.getTitre(), m.getDescription(), m.getOrdre(),
                avecRessources ? m.getRessources().stream().map(RessourceResponse::from).toList() : null);
    }
}
