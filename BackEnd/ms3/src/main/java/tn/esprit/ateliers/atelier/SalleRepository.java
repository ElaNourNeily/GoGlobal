package tn.esprit.ateliers.atelier;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;

interface SalleRepository extends JpaRepository<Salle, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Salle s order by s.id")
    List<Salle> lockAll();
}
