package tn.esprit.ateliers.atelier;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

interface AtelierRepository extends JpaRepository<Atelier, UUID> {
    @Query("""
            select count(a) from Atelier a
            where (:id is null or a.id <> :id)
            and lower(a.salle) = lower(:salle) and a.debut < :fin and a.fin > :debut
            """)
    long countOverlaps(UUID id, String salle, java.time.LocalDateTime debut, java.time.LocalDateTime fin);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Atelier a where a.id = :id")
    Optional<Atelier> lockById(@Param("id") UUID id);
}
