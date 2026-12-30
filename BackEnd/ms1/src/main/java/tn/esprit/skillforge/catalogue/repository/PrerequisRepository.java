package tn.esprit.skillforge.catalogue.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.skillforge.catalogue.domain.Prerequis;

import java.util.List;
import java.util.UUID;

public interface PrerequisRepository extends JpaRepository<Prerequis, UUID> {

    List<Prerequis> findByFormationId(UUID formationId);

    List<Prerequis> findByRequisId(UUID requisId);

    boolean existsByFormationIdAndRequisId(UUID formationId, UUID requisId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Prerequis p where p.formationId = :id or p.requisId = :id")
    void deleteAllInvolving(@Param("id") UUID id);
}
