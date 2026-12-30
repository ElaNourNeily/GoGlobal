package tn.esprit.ateliers.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import tn.esprit.ateliers.atelier.Reservation;

public final class ReservationDtos {
    private ReservationDtos() {}

    public record ReservationInput(@NotNull UUID atelierId, @NotNull UUID etudiantId, UUID creneauId) {
        public ReservationInput(UUID atelierId, UUID etudiantId) { this(atelierId, etudiantId, null); }
    }
    public record ReservationPatch(@NotNull Reservation.Statut statut) {}
    public record ReservationView(UUID id, UUID atelierId, UUID etudiantId, Reservation.Statut statut,
            UUID creneauId, Reservation.Presence presence) {}
}
