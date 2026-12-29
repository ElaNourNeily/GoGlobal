package tn.esprit.skillforge.catalogue.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.esprit.skillforge.catalogue.domain.TypeRessource;

import java.util.UUID;

public record RessourceCreateRequest(
        @NotNull UUID moduleId,
        @NotNull TypeRessource type,
        @NotBlank @Size(max = 200) String titre,
        @NotBlank @Size(max = 1000) @Pattern(regexp = "^https?://\\S+$", message = "doit être une URL http(s)")
        @Schema(example = "https://exemple.tn/cours/java/intro.pdf") String url,
        @Min(1) @Max(10000) Integer dureeMinutes) {
}
