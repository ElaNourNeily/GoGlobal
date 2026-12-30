package tn.esprit.skillforge.catalogue.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.skillforge.catalogue.domain.Module;

import java.util.UUID;

public interface ModuleRepository extends JpaRepository<Module, UUID> {
}
