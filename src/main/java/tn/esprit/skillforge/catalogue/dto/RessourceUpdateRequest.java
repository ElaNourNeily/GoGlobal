package tn.esprit.skillforge.catalogue.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.esprit.skillforge.catalogue.domain.TypeRessource;

public record RessourceUpdateRequest(
        TypeRessource type,
        @Size(max = 200) @Pattern(regexp = ".*\\S.*", message = "ne doit pas être vide") String titre,
        @Size(max = 1000) @Pattern(regexp = "^https?://\\S+$", message = "doit être une URL http(s)") String url,
        @Min(1) @Max(10000) Integer dureeMinutes) {
}
