package tn.esprit.skillforge.catalogue.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import tn.esprit.skillforge.catalogue.domain.Formation;

import java.util.UUID;

public interface FormationRepository extends JpaRepository<Formation, UUID>, JpaSpecificationExecutor<Formation> {
}
