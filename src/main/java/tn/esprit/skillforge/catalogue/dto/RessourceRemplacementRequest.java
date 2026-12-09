package tn.esprit.skillforge.catalogue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.esprit.skillforge.catalogue.domain.TypeRessource;

/** Remplacement du contenu d'une ressource (UML : Ressource.remplacer()). */
public record RessourceRemplacementRequest(
        TypeRessource type,
        @Size(max = 200) @Pattern(regexp = ".*\\S.*", message = "ne doit pas être vide") String titre,
        @NotBlank @Size(max = 1000) @Pattern(regexp = "^https?://\\S+$", message = "doit être une URL http(s)") String url) {
}
