package tn.esprit.skillforge.catalogue.versioning;

import tn.esprit.skillforge.catalogue.domain.TypeRessource;

import java.util.List;
import java.util.UUID;

/** Instantané sérialisable (JSON) du contenu d'une formation à une version donnée. */
public record FormationSnapshot(
        String titre,
        String description,
        String niveau,
        String categorie,
        Integer dureeEstimeeHeures,
        List<ModuleSnapshot> modules,
        List<PrerequisSnapshot> prerequis) {

    public record ModuleSnapshot(UUID id, String titre, String description, int ordre, List<RessourceSnapshot> ressources) { }

    public record RessourceSnapshot(UUID id, TypeRessource type, String titre, String url) { }

    public record PrerequisSnapshot(UUID requisId, String requisTitre, boolean obligatoire) { }
}
