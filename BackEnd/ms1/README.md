# SkillForge — MS1 · Catalogue pédagogique

> Local integration uses the unauthenticated setup described in [BackEnd README](../README.md). Older authentication examples below are historical.

Microservice **Spring Boot + MySQL** qui gère les **formations, modules, ressources et prérequis** de la plateforme
SkillForge (module Applications Web Distribuées, ESPRIT 2026-2027). Étudiant 1 · base privée `catalogue_db`.

| | |
|---|---|
| Port | **8090** (plage de l'équipe 8090 – 8095) |
| Nom Eureka | `ms-catalogue` |
| Java / Spring | Java 21 (compilé `--release 21`, fonctionne avec un JDK ≥ 21) · Spring Boot 3.5 · Spring Cloud 2025.0 |
| Documentation API | http://localhost:8090/swagger-ui.html |

## Ce que le service fait (et où le cours est appliqué)

| Exigence de la présentation / du cours | Réalisation |
|---|---|
| CRUD Formation · Module · Ressource · Prérequis | `/api/v1/formations`, `/modules`, `/ressources`, `/prerequis` (200 / 201 / 204 / 400 / 404 / 409) |
| Contrat REST de l'annexe (POST, GET, GET{id}, PATCH, DELETE ; `publication`, `impact`) | tous présents, plus `archivage`, `versions`, `parcours`, `modules/ordre`, `remplacement` |
| **Algorithme 1 — graphe des prérequis, détection de cycles** | `graph/PrerequisiteGraph` : DFS 3 couleurs et BFS **itératifs**, fermeture transitive, tri topologique (parcours recommandé). Un arc créant un cycle est refusé : **409** avec le chemin du cycle |
| **Algorithme 2 — versionnement et analyse d'impact** | `versioning/SnapshotDiff` + `VersioningService` : instantané JSON à chaque publication/modification, diff lisible, niveau d'impact FAIBLE / MOYEN / ELEVE selon les formations publiées qui en dépendent |
| Synchrone : API consultée par MS3 et MS6 | `GET /internal/v1/formations/{id}/statut` (contrat interne, jamais routé par la Gateway) |
| Asynchrone : publie `FormationPublished` → MS3, MS6 | RabbitMQ, exchange topic `skillforge.events`, clé `formation.published`, `eventId`, message persistant, confirmations broker. Pattern **outbox transactionnelle** : aucun événement perdu si RabbitMQ est arrêté |
| Chap. 4 Eureka + Actuator | client Eureka, `eureka.client.healthcheck.enabled=true`, `/actuator/health` (+ sondes liveness/readiness), `info`, `metrics` |
| Keycloak (resource server) | validation des JWT, rôles lus dans `resource_access.apiGateway.roles`, règles par `@PreAuthorize`, 401/403 |
| Faible couplage (diapo 18) | base privée, aucun appel sortant, événements idempotents, mode dégradé, contrats versionnés `/v1` |
| Observabilité | `X-Correlation-Id` propagé dans les logs et la réponse |

### Règles métier principales

* Une formation naît **BROUILLON** (version 1) ; `PUBLIEE` exige : ≥ 1 module, ≥ 1 ressource par module, graphe de prérequis
  acyclique, prérequis **obligatoires** déjà publiés. Sinon **409** avec la raison.
* Modifier une formation **publiée** (titre, module, ressource, prérequis…) incrémente `version` ; la republier émet un nouvel
  événement avec la nouvelle version. `versionPubliee` indique la dernière version diffusée.
* Seul un **brouillon** se supprime (409 sinon) ; une formation diffusée s'**archive** (les autres services la référencent).
* Les **étudiants** (tout rôle sans `TEACHER`/`ADMIN`) ne voient que les formations `PUBLIEE` (les autres : 404).
* Une formation publiée garde toujours ≥ 1 module et chaque module ≥ 1 ressource.

## Lancer le service

Prérequis : JDK 21+ , Maven (ou le wrapper d'IntelliJ), Docker (optionnel).

```bash
# 1. Infrastructure locale (MySQL + RabbitMQ)
docker compose up -d mysql rabbitmq
#    MySQL du conteneur : port 3307 côté PC (pour ne pas gêner XAMPP/WAMP sur 3306)
#    DB_URL=jdbc:mysql://localhost:3307/catalogue_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC DB_PASSWORD=root

# 2. Le service (jeu de données de démonstration : SEED_DATA=true)
SEED_DATA=true DB_PASSWORD=root mvn spring-boot:run
```

Dans **IntelliJ** : ouvrir le dossier, laisser Maven importer, lancer `CatalogueApplication`
(*Run → Edit Configurations → Environment variables* : `DB_PASSWORD=root;SEED_DATA=true`).
Avec XAMPP/WAMP, MySQL est sur 3306 avec `root` sans mot de passe : aucune variable nécessaire (`createDatabaseIfNotExist`).

Sans MySQL (démo rapide) : `mvn spring-boot:run -Dspring-boot.run.arguments="--spring.datasource.url=jdbc:h2:mem:cat;MODE=MySQL --spring.datasource.username=sa --spring.datasource.password="`.

| Variable | Défaut | Rôle |
|---|---|---|
| `PORT` | `8090` | port HTTP |
| `DB_URL` `DB_USER` `DB_PASSWORD` | MySQL local, `root`, vide | base `catalogue_db` |
| `EUREKA_ENABLED` / `EUREKA_URL` | `true` / `http://localhost:8761/eureka` | `false` pour tourner sans serveur Eureka |
| `RABBITMQ_HOST` `RABBITMQ_PORT` `RABBITMQ_USER` `RABBITMQ_PASSWORD` | `localhost`, `5672`, `guest`, `guest` | broker |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8080/realms/SkillForge` | issuer des JWT |
| `KEYCLOAK_JWK_SET_URI` | `<issuer>/protocol/openid-connect/certs` | clés de signature |
| `KEYCLOAK_CLIENT_ID` | `apiGateway` | client Keycloak dont on lit les rôles |
| `SEED_DATA` | `false` | crée 4 formations de démonstration (parcours Java → POO → Spring Boot) |

Le démarrage **ne dépend pas** de Keycloak, de RabbitMQ ni d'Eureka (tous trois sont contactés paresseusement) : seul MySQL est
indispensable.

## Tester

```bash
mvn verify        # tests unitaires (graphe, diff, convertisseur JWT) + tests d'intégration de toute l'API (H2, JWT simulés)
```

* `docs/requests.http` : scénario complet dans le client HTTP d'IntelliJ (obtention des jetons Keycloak, création, publication,
  impact, contrat interne, 401 / 403).
* Keycloak de démonstration : `docker compose up -d keycloak` importe `keycloak/skillforge-realm.json`
  (realm `SkillForge`, client `apiGateway` / secret `skillforge-dev-secret`, utilisateurs `teacher1` et `student1` — mots de passe
  identiques au nom, **développement uniquement**).
* RabbitMQ : console http://localhost:15672 (guest/guest). Après une publication, l'événement apparaît sur l'exchange
  `skillforge.events` ; il faut une **queue liée** (déclarée par MS3/MS6, ou à la main : binding `formation.published`) pour le voir arriver.

## Structure

```
src/main/java/tn/esprit/skillforge/catalogue/
├─ domain/       Formation, Module, Ressource, Prerequis, FormationVersion, OutboxEvent (+ enums)
├─ graph/        PrerequisiteGraph          ← algorithme 1 (Java pur)
├─ versioning/   FormationSnapshot, SnapshotDiff ← algorithme 2 (Java pur)
├─ service/      FormationService, ModuleService, RessourceService, PrerequisService, VersioningService, OutboxService
├─ messaging/    FormationPublishedEvent, OutboxRelay (→ RabbitMQ), OutboxHealthIndicator
├─ web/          contrôleurs REST (/api/v1 et /internal/v1)
├─ dto/          requêtes / réponses (records) + validation
├─ config/       SecurityConfig, convertisseur Keycloak, OpenAPI, RabbitMQ, X-Correlation-Id
└─ exception/    erreurs métier + GlobalExceptionHandler (RFC 9457)
docs/            diagrammes.md (UML Mermaid), requests.http, integration-equipe.md
```

## Pour le dépôt Git de l'équipe (grille AWD)

* copier ce projet dans `SkillForge/Backend/ms-catalogue/` ;
* copier `docs/diagrammes.md` dans `Documentation/Diagrams/` et les captures Swagger / Eureka / RabbitMQ dans `Documentation/` ;
* `docs/integration-equipe.md` : routes de la Gateway, client OpenFeign de MS3, client Python de MS6, contrat de l'événement ;
* commits personnels réguliers (un commit par bloc : entités, CRUD, graphe, publication, sécurité, tests…).

## Limites connues / choix assumés

* L'ordre des événements n'est garanti que par formation et par instance du relais ; les consommateurs doivent ignorer une
  version ≤ à celle déjà connue (et tout `eventId` déjà traité).
* La détection de cycle et l'écriture de l'arc ne sont pas verrouillées entre deux requêtes strictement simultanées ; le
  contrôle global `GET /api/v1/prerequis/verification` et le contrôle à la publication rattrapent ce cas.
* Pas de Config Server : la configuration passe par `application.yml` et des variables d'environnement.
* `ddl-auto=update` convient au projet ; pour la production, remplacer par des migrations (Flyway).


## Docker (cours Docker : Atelier 1 et Atelier 2)

Toute la stack (MySQL, RabbitMQ, Keycloak avec le realm SkillForge, serveur Eureka de démonstration et le MS1) démarre avec
**une seule commande** :

```bash
docker compose up -d --build
docker compose ps
```

Le guide pas à pas (installation de Docker Desktop, `docker build`, `docker run`, Docker Hub, KillerCoda, Docker Compose,
dépannage) est dans **[docs/DOCKER.md](docs/DOCKER.md)**.

| Fichier | Rôle |
|---|---|
| `Dockerfile` | image du MS1 (build Maven puis exécution Java 21, utilisateur non root, `HEALTHCHECK` sur `/actuator/health`) |
| `docker-compose.yml` | stack complète en local (`build:` + `image:`) |
| `docker-compose.cloud.yml` | même stack sans `build:` : les images viennent de Docker Hub (KillerCoda) |
| `keycloak/Dockerfile` | Keycloak avec le realm importé dans l'image |
| `eureka-server/` | serveur Eureka de démonstration (le serveur d'équipe le remplace) |
| `.env.example` | ports et nom Docker Hub à adapter (copier en `.env`) |
