package tn.esprit.skillforge.catalogue.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.skillforge.catalogue.domain.NiveauFormation;
import tn.esprit.skillforge.catalogue.domain.TypeRessource;
import tn.esprit.skillforge.catalogue.dto.FormationCreateRequest;
import tn.esprit.skillforge.catalogue.dto.FormationResponse;
import tn.esprit.skillforge.catalogue.dto.ModuleCreateRequest;
import tn.esprit.skillforge.catalogue.dto.ModuleResponse;
import tn.esprit.skillforge.catalogue.dto.PrerequisCreateRequest;
import tn.esprit.skillforge.catalogue.dto.RessourceCreateRequest;
import tn.esprit.skillforge.catalogue.repository.FormationRepository;

import java.util.UUID;

/** Jeu de données de démonstration (SEED_DATA=true) : parcours Java → POO → Spring Boot. */
@Component
@ConditionalOnProperty(name = "skillforge.seed.enabled", havingValue = "true")
public class CatalogueSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogueSeeder.class);

    private final FormationService formations;
    private final ModuleService modules;
    private final RessourceService ressources;
    private final PrerequisService prerequis;
    private final FormationRepository repository;

    public CatalogueSeeder(FormationService formations, ModuleService modules, RessourceService ressources,
                           PrerequisService prerequis, FormationRepository repository) {
        this.formations = formations;
        this.modules = modules;
        this.ressources = ressources;
        this.prerequis = prerequis;
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            log.info("Catalogue non vide : jeu de données de démonstration ignoré.");
            return;
        }
        UUID java = formation("Java : les fondamentaux", "Syntaxe, types, structures de contrôle, collections.",
                NiveauFormation.DEBUTANT, "Java", 20, "Premiers pas", "Collections et exceptions");
        UUID poo = formation("Programmation orientée objet", "Classes, héritage, polymorphisme, interfaces.",
                NiveauFormation.INTERMEDIAIRE, "Java", 25, "Classes et objets", "Héritage et polymorphisme");
        UUID spring = formation("Spring Boot et microservices", "API REST, Eureka, Gateway, RabbitMQ, Keycloak.",
                NiveauFormation.AVANCE, "Java", 40, "API REST", "Découverte de services", "Sécurité avec Keycloak");
        UUID angular = formation("Angular : applications côté client", "Composants, services, routage.",
                NiveauFormation.INTERMEDIAIRE, "Web", 30, "Composants", "Services et HTTP");

        prerequis.creer(new PrerequisCreateRequest(poo, java, true));
        prerequis.creer(new PrerequisCreateRequest(spring, poo, true));
        prerequis.creer(new PrerequisCreateRequest(angular, java, false));

        formations.publier(java);
        formations.publier(poo);
        formations.publier(spring);
        log.info("Jeu de données de démonstration créé : 4 formations (3 publiées, 1 brouillon).");
    }

    private UUID formation(String titre, String description, NiveauFormation niveau, String categorie, int heures,
                           String... titresModules) {
        FormationResponse f = formations.creer(new FormationCreateRequest(titre, description, niveau, categorie, heures));
        for (String titreModule : titresModules) {
            ModuleResponse m = modules.creer(new ModuleCreateRequest(f.id(), titreModule, null, null));
            ressources.creer(new RessourceCreateRequest(m.id(), TypeRessource.VIDEO, "Vidéo : " + titreModule,
                    "https://exemple.tn/skillforge/" + m.id() + "/video", 30));
            ressources.creer(new RessourceCreateRequest(m.id(), TypeRessource.PDF, "Support : " + titreModule,
                    "https://exemple.tn/skillforge/" + m.id() + "/support.pdf", 15));
        }
        return f.id();
    }
}
