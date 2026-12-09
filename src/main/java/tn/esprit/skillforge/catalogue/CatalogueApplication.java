package tn.esprit.skillforge.catalogue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * SkillForge - MS1 : Catalogue pédagogique (formations, modules, ressources, prérequis).
 * Spring Boot · MySQL (catalogue_db) · Eureka · RabbitMQ (émetteur) · Keycloak (resource server).
 */
@SpringBootApplication
@EnableScheduling
public class CatalogueApplication {

    public static void main(String[] args) {
        // Byte Buddy (utilisé par Hibernate) refuse un JDK plus récent que ceux qu'il connaît (ex. JDK 27) sans ce drapeau.
        System.setProperty("net.bytebuddy.experimental", System.getProperty("net.bytebuddy.experimental", "true"));
        SpringApplication.run(CatalogueApplication.class, args);
    }
}
