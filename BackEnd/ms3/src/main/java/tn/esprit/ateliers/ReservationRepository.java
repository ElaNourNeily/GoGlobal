package tn.esprit.ateliers;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {
    long countByAtelierIdAndStatut(UUID atelierId, Reservation.Statut statut);
    boolean existsByAtelierIdAndEtudiantId(UUID atelierId, UUID etudiantId);
    boolean existsByAtelierId(UUID atelierId);
}
