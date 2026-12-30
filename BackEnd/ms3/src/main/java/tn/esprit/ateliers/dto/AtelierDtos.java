package tn.esprit.ateliers.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.UUID;

public final class AtelierDtos {
    private AtelierDtos() {}

    public record AtelierInput(@NotBlank @Size(max=200) String titre,
            @NotNull UUID formationRef, @NotNull UUID responsableId,
            @NotBlank @Size(max=100) String salle, @NotNull LocalDateTime debut,
            @NotNull LocalDateTime fin, @Min(1) @Max(10000) int capacite) {}
    public record AtelierPatch(@Size(min=1,max=200) String titre, UUID formationRef,
            UUID responsableId, @Size(min=1,max=100) String salle,
            LocalDateTime debut, LocalDateTime fin, @Min(1) @Max(10000) Integer capacite) {}
    public record AtelierView(UUID id, String titre, UUID formationRef, UUID responsableId,
            String salle, LocalDateTime debut, LocalDateTime fin, int capacite, long version,
            LocalDateTime presencesValideesLe) {}

    public record AtelierStatus(UUID id, String statut) {}
}
