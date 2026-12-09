package tn.esprit.skillforge.catalogue.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.skillforge.catalogue.domain.Ressource;

import java.util.UUID;

public interface RessourceRepository extends JpaRepository<Ressource, UUID> {
}
