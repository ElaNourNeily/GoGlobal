package tn.esprit.skillforge.catalogue.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ModuleCreateRequest(
        @NotNull UUID formationId,
        @NotBlank @Size(max = 200) String titre,
        @Size(max = 2000) String description,
        @Min(1) @Schema(description = "Position souhaitée (1 = premier). Absent = ajouté à la fin.") Integer ordre) {
}
