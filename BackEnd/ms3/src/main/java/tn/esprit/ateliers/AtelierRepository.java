package tn.esprit.ateliers;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface AtelierRepository extends JpaRepository<Atelier, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Atelier a where a.id = :id")
    Optional<Atelier> lockById(@Param("id") UUID id);
}
