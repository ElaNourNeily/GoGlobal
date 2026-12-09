package tn.esprit.skillforge.catalogue.dto;

import tn.esprit.skillforge.catalogue.domain.Prerequis;

import java.util.UUID;

public record PrerequisResponse(UUID id, UUID formationId, UUID requisId, String requisTitre, boolean obligatoire) {

    public static PrerequisResponse from(Prerequis p, String requisTitre) {
        return new PrerequisResponse(p.getId(), p.getFormationId(), p.getRequisId(), requisTitre, p.isObligatoire());
    }
}
