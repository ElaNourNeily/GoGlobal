package tn.esprit.ateliers.atelier;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface CreneauRepository extends JpaRepository<Creneau, UUID> {
    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"atelier", "salle"})
    Optional<Creneau> findById(UUID id);

    Optional<Creneau> findByAtelierId(UUID atelierId);
    boolean existsBySalleId(UUID salleId);
}
