package tn.esprit.skillforge.catalogue.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ModuleUpdateRequest(
        @Size(max = 200) @Pattern(regexp = ".*\\S.*", message = "ne doit pas être vide") String titre,
        @Size(max = 2000) String description,
        @Min(1) Integer ordre) {
}
