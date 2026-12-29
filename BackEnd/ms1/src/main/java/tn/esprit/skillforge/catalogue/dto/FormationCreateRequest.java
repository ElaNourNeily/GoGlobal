package tn.esprit.skillforge.catalogue.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.esprit.skillforge.catalogue.domain.NiveauFormation;

@Schema(description = "Création d'une formation (créée en BROUILLON, version 1)")
public record FormationCreateRequest(
        @NotBlank @Size(max = 200) @Schema(example = "Java : les fondamentaux") String titre,
        @Size(max = 2000) String description,
        NiveauFormation niveau,
        @Size(max = 100) @Schema(example = "Java") String categorie,
        @Min(1) @Max(2000) Integer dureeEstimeeHeures) {
}
