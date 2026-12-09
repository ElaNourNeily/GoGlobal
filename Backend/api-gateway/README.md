# SkillForge API Gateway

Independent Java 17 / Spring Boot 4.2.0 / Spring Cloud 2026.0.0 Maven project.
Open this folder's pom.xml in a new IntelliJ window. The wrapper uses Maven 3.9.16 for compatibility with IntelliJ 2025.2.

## Run

Start Eureka Server on port 8761, then run from this folder:

```powershell
.\mvnw.cmd spring-boot:run
```

Gateway: http://localhost:8080
Health: http://localhost:8080/actuator/health
Eureka dashboard: http://localhost:8761
Build and tests: `.\mvnw.cmd verify`
Set JAVA_HOME to your Java 17 (or newer) JDK if needed.

## Service registration and routes

Backends must register under these spring.application.name values:

- ms-catalogue: /api/v1/formations, /modules, /ressources, /prerequis
- ms-competitions: /api/v1/competitions, /defis, /manches, /participations
- ms-ateliers: /api/v1/ateliers, /reservations, /creneaux, /salles
- ms-evaluations: /api/v1/evaluations, /questions, /tentatives, /reponses, /resultats
- ms-certifications: /api/v1/portfolios, /realisations, /certificats, /preuves
- ms-feedback-reclamations: /api/v1/feedbacks, /reclamations, /historique-traitements

Each abbreviated path above has the /api/v1 prefix. Child paths are included and forwarded unchanged. For example, GET http://localhost:8080/api/v1/formations routes through Eureka to ms-catalogue.
A registered, running backend is required: a route returns HTTP 503 when no instance is available. Internal /internal/v1 paths are not exposed through this gateway.
FastAPI does not register automatically: MS6 needs a Eureka client that registers its reachable host and port under ms-feedback-reclamations.
The MS6 routes follow the revised feedback/complaint service in the presentation; the older recommendations annex is not used. Additional CRUD resource paths are conventions to align with the backend implementations.

## Environment overrides

- SERVER_PORT: 8080
- EUREKA_URL: http://localhost:8761/eureka/ (use the Eureka container hostname in Docker)
- FRONTEND_ORIGIN: http://localhost:4200

This is a local development routing configuration. Keycloak JWT validation is not configured yet: the presentation does not provide a realm/issuer URL or audience. Configure authentication before using protected APIs outside local development. Config Server and Docker deployment are separate components and are not required to start this project.

References: SkillForge presentation, architecture page 7 and REST contracts; https://docs.spring.io/spring-cloud-gateway/reference/configprops.html
