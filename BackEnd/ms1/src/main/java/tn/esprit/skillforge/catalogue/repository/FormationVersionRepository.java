package tn.esprit.skillforge.catalogue.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.skillforge.catalogue.domain.FormationVersion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FormationVersionRepository extends JpaRepository<FormationVersion, UUID> {

    List<FormationVersion> findByFormationIdOrderByVersionDesc(UUID formationId);

    Optional<FormationVersion> findByFormationIdAndVersion(UUID formationId, int version);

    @Modifying(flushAutomatically = true)
    @Query("delete from FormationVersion v where v.formationId = :id")
    void deleteAllByFormation(@Param("id") UUID id);
}
