package tn.esprit.ateliers.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class PlanificationDtos {
    private PlanificationDtos() {}

    public record SalleInput(@NotBlank @Size(max=100) String nom, @Min(1) @Max(10000) int capacite) {}
    public record Plage(@NotNull LocalDateTime debut, @NotNull LocalDateTime fin) {}
    public record Planification(@NotEmpty @Size(max=100) List<@NotNull @Valid Plage> plages) {}
    public record CreneauView(UUID id, UUID atelierId, UUID salleId, LocalDateTime debut, LocalDateTime fin) {}
    public record Presences(@NotNull Set<@NotNull UUID> presents) {}

    public record SalleView(UUID id, String nom, int capacite) {}
}
