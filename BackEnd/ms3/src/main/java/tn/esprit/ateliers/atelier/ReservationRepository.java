package tn.esprit.ateliers.atelier;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

interface ReservationRepository extends JpaRepository<Reservation, UUID> {
    java.util.List<Reservation> findAllByAtelierId(UUID atelierId);
    long countByAtelierIdAndStatut(UUID atelierId, Reservation.Statut statut);
    boolean existsByAtelierIdAndEtudiantId(UUID atelierId, UUID etudiantId);
    boolean existsByAtelierId(UUID atelierId);
}
