package tn.esprit.ateliers;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.UUID;

public final class ApiModels {
    private ApiModels() {}
    public record AtelierInput(@NotBlank @Size(max=200) String titre,
            @NotNull UUID formationRef, @NotNull UUID responsableId,
            @NotBlank @Size(max=100) String salle, @NotNull LocalDateTime debut,
            @NotNull LocalDateTime fin, @Min(1) @Max(10000) int capacite) {}
    public record AtelierPatch(@Size(min=1,max=200) String titre, UUID formationRef,
            UUID responsableId, @Size(min=1,max=100) String salle,
            LocalDateTime debut, LocalDateTime fin, @Min(1) @Max(10000) Integer capacite) {}
    public record ReservationInput(@NotNull UUID atelierId, @NotNull UUID etudiantId) {}
    public record ReservationPatch(@NotNull Reservation.Statut statut) {}
    public record ReservationView(UUID id, UUID atelierId, UUID etudiantId, Reservation.Statut statut) {
        static ReservationView from(Reservation r) {
            return new ReservationView(r.id, r.atelier.getId(), r.etudiantId, r.statut);
        }
    }
    public record AtelierStatus(UUID id, String statut) {}
}

