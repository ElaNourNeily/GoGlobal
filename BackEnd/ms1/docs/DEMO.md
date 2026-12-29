# Démo MS1 Catalogue — déroulé selon la grille d'évaluation

Durée visée : 8 à 10 minutes. Port du service : **8090**.

## 1. Correspondance avec la grille

| Critère de la grille | Ce que MS1 montre | Où le voir |
|---|---|---|
| Micro-service Spring Boot (1,5) — individuel | API REST complète : Formation, Module, Ressource, Prérequis | Swagger `http://localhost:8090/swagger-ui.html` |
| Compréhension du code (3) — individuel | Architecture en couches, règles métier, algorithmes | `README.md`, `docs/diagrammes.md` |
| Micro-service technologie avancée + BD (2) | JPA/Hibernate sur MySQL `catalogue_db`, outbox transactionnel, versioning | phpMyAdmin, tables `formation`, `module`, `ressource`, `prerequis`, `formation_version`, `outbox_event` |
| Serveur de découverte Eureka (1) — équipe | MS1 s'enregistre sous le nom `ms-catalogue` | Console Eureka `http://localhost:8761` (serveur de l'équipe) |
| Config Server (1) — équipe | Non fourni par MS1 : la configuration est externalisée par variables d'environnement | `application.yml` |
| Gateway (1) — équipe | Routes à ajouter : voir `docs/integration-equipe.md` | Gateway de l'équipe |
| Sécurité (1,5) — équipe | MS1 = resource server Keycloak (JWT, rôles `resource_access.apiGateway.roles`) ; 401 / 403 / 201 | Swagger + jetons Keycloak |
| Git et documentation (1) — équipe | README, diagrammes UML, guide d'intégration, requêtes de test, branche `catalogue` | dépôt GitHub |
| Docker compose (2) — équipe | `docker-compose.yml` (MySQL, RabbitMQ, Keycloak, MS1) | racine du dépôt |
| Partie front (2) — équipe | Non fournie par MS1 : le front consomme `/api/v1` | — |
| Communication entre les MS (2) — équipe | Synchrone : `/internal/v1/formations/{id}/statut` (pour OpenFeign). Asynchrone : événement `FormationPublished` sur RabbitMQ | Swagger groupe `2-api-interne`, table `outbox_event` |
| Valeurs ajoutées (2) — équipe | Graphe de prérequis (cycles refusés), parcours recommandé, versioning et analyse d'impact, outbox, erreurs RFC 9457, `X-Correlation-Id`, 35 tests automatiques | voir scénario ci-dessous |

## 2. Avant la démo (check-list)

1. XAMPP : **MySQL** démarré (Tomcat arrêté pour libérer le port 8080).
2. Keycloak démarré (`kc.bat start-dev`), realm **SkillForge** importé.
3. IntelliJ : lancer `CatalogueApplication` avec la variable `SEED_DATA=true` (données de démonstration).
   Sans serveur Eureka, ajouter `EUREKA_ENABLED=false` pour éviter les erreurs dans la console.
4. Navigateur : onglets Swagger, phpMyAdmin, console Keycloak.
5. Un jeton dure 5 minutes : en redemander un juste avant la démo.

Jeton enseignant copié dans le presse-papiers (cmd) :

```
powershell -Command "(Invoke-RestMethod -Method Post -Uri http://localhost:8080/realms/SkillForge/protocol/openid-connect/token -Body @{grant_type='password';client_id='apiGateway';client_secret='skillforge-dev-secret';username='teacher1';password='teacher1'}).access_token | Set-Clipboard"
```

Pour l'étudiant, remplacer `teacher1` par `student1` (utilisateur et mot de passe).

## 3. Scénario

### A. Le micro-service et sa base (Spring Boot, BD)
1. Swagger : montrer les deux groupes (`1-api-publique`, `2-api-interne`) et les routes `/api/v1/formations`, `modules`, `ressources`, `prerequis`.
2. phpMyAdmin : base `catalogue_db`, tables créées automatiquement par Hibernate (`ddl-auto: update`).
3. Dire : une base privée par service, aucune clé étrangère vers un autre service.

### B. Sécurité (Keycloak)
1. Swagger **sans** jeton : `GET /api/v1/formations` → **401**.
2. Jeton `teacher1` → **Authorize** → `POST /api/v1/formations` → **201**.
3. Jeton `student1` → même `POST` → **403**.
4. Avec `student1` : `GET /api/v1/formations` ne montre que les formations **publiées**.
5. Dire : authentification (qui es-tu ? 401) contre autorisation (as-tu le droit ? 403). Le rôle est lu dans le jeton, sans rappeler Keycloak.

### C. Règles métier et valeurs ajoutées
1. Cycle de prérequis (jeu de données : POO exige Java, Spring exige POO) : créer « Java exige Spring » via `POST /api/v1/prerequis` → **409** avec le chemin du cycle.
2. `GET /api/v1/formations/{id}/parcours` (Spring) : ordre recommandé Java → POO → Spring (tri topologique).
3. Modifier une formation publiée → la version de contenu augmente ; `GET .../versions` et `GET .../impact` montrent les différences et le niveau d'impact (FAIBLE, MOYEN, ELEVE).
4. `DELETE` sur une formation publiée → **409** (on l'archive, on ne la supprime pas).

### D. Communication entre les micro-services
1. Synchrone : jeton de service (grant `client_credentials`) puis `GET /internal/v1/formations/{id}/statut` : c'est ce qu'appellera MS3 avec OpenFeign.
2. Asynchrone : `POST /api/v1/formations/{id}/publication` ; ouvrir la table `outbox_event` (une ligne `formation.published`).
   Si RabbitMQ tourne, la ligne passe à « publiée » et le message apparaît sur l'exchange `skillforge.events`.
   Si RabbitMQ est arrêté, l'événement reste en attente et partira plus tard : rien n'est perdu (motif outbox).

### E. Qualité, Git et documentation
1. IntelliJ : Maven > Lifecycle > `test` → **35 tests, 0 échec**.
2. Dépôt : `README.md`, `docs/diagrammes.md`, `docs/integration-equipe.md`, `docs/requests.http`, branche `catalogue`.

## 4. Limites à annoncer honnêtement

- Config Server, Gateway, Eureka (serveur), Docker compose global et front relèvent de l'équipe ; MS1 fournit ce dont ils ont besoin pour s'y brancher.
- Sans serveur Eureka, l'enregistrement est désactivé en local (`EUREKA_ENABLED=false`).
