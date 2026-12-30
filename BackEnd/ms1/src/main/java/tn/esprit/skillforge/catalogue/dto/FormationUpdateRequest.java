package tn.esprit.skillforge.catalogue.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.esprit.skillforge.catalogue.domain.NiveauFormation;

/** PATCH : seuls les champs présents sont modifiés. */
@Schema(description = "Modification partielle d'une formation (PATCH)")
public record FormationUpdateRequest(
        @Size(max = 200) @Pattern(regexp = ".*\\S.*", message = "ne doit pas être vide") String titre,
        @Size(max = 2000) String description,
        NiveauFormation niveau,
        @Size(max = 100) String categorie,
        @Min(1) @Max(2000) Integer dureeEstimeeHeures) {
}
