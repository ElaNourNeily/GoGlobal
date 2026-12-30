# SkillForge — MS2 Compétitions éducatives (autonome)

> Local integration uses the unauthenticated setup described in [BackEnd README](../../README.md). Older authentication examples below are historical.

Extraction du véritable backend MS2, branche `ms2Yassine` du dépôt GoGlobal, commit `990eecc6d7db1de1a62ad1e705e9c6002665cb78`. Ce dossier est un projet Maven indépendant : aucun Eureka, Gateway, Keycloak, OpenFeign, RabbitMQ, Docker ou Config Server n'est nécessaire.

Conservés : entités, enums, DTO, mappers, repositories, contrôleurs, logique métier, règles de validation, recherche, pagination, génération de manches, participations, scores, pénalités et classements. Swagger et Actuator restent présents pour les tests. Les versions du projet d'origine sont conservées : Java 21, Spring Boot 4.2.0, Maven Wrapper 3.10.2 et Springdoc 3.2.1.

## 1. Configuration MySQL

Démarrer le serveur MySQL (Workbench est uniquement le client). Exécuter `sql/init.sql` si nécessaire. Le projet crée ou actualise automatiquement les tables `competitions`, `defis` et `participations` avec Hibernate. Il ne contient pas de sauvegarde des données personnelles.

Fichier : `src/main/resources/application.properties`.

Valeurs par défaut (installation de Yassine) :

| Paramètre | Valeur |
| --- | --- |
| MS2 | 8082 |
| MySQL | localhost:3307 |
| Base | competitions_db |
| Utilisateur MySQL | root |
| Mot de passe MySQL | vide |

Pour un MySQL sur 3306 ou avec mot de passe, adapter les valeurs via les variables d'environnement `DB_PORT`, `DB_PASSWORD`, `DB_USERNAME`, `DB_HOST`, `DB_NAME`, sans publier de mot de passe dans Git. Exemple PowerShell (mot de passe demandé sans affichage en clair) :

```powershell
$env:DB_PORT = "3306"
$credential = Get-Credential -UserName "root" -Message "Connexion MySQL"
$env:DB_USERNAME = $credential.UserName
$env:DB_PASSWORD = $credential.GetNetworkCredential().Password
.\mvnw.cmd spring-boot:run
```

Si le serveur MySQL est sur 3307 avec root sans mot de passe, aucune modification n'est nécessaire.

## 2. Ouvrir et démarrer avec IntelliJ IDEA

1. Extraire l'archive.
2. File > Open : sélectionner directement le dossier `ms-competitions` contenant le `pom.xml`.
3. Charger le projet Maven, choisir JDK 21 et autoriser l'import Maven. Ne pas créer un projet Maven séparé et ne pas changer les versions.
4. Démarrer `src/main/java/com/skillforge/competitions/MsCompetitionsApplication.java` avec Run.

Alternative dans PowerShell, depuis le dossier du projet :

```powershell
.\mvnw.cmd spring-boot:run
```

Pour créer un JAR sans exécuter les tests nécessitant MySQL :

```powershell
.\mvnw.cmd clean package -DskipTests
java -jar target\ms-competitions-0.0.1-SNAPSHOT.jar
```

## 3. Vérifier

- Santé : http://localhost:8082/actuator/health (attendu : status UP).
- Swagger : http://localhost:8082/swagger-ui.html
- OpenAPI JSON : http://localhost:8082/v3/api-docs
- Liste : http://localhost:8082/api/v1/competitions
- Défis : http://localhost:8082/api/v1/defis
- Participations : http://localhost:8082/api/v1/participations

Dans Swagger, les routes métier existantes sont conservées, sans bouton Authorize ni JWT.

Pour tester un parcours complet : depuis le dossier du projet dans une fenêtre PowerShell, MS2 et MySQL déjà démarrés :

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\test-ms2.ps1
```

Attention : ce script crée une compétition de démonstration, un défi, une participation et un score de 85, puis vérifie le classement. Utiliser une base de développement.

Tests unitaires de pénalité (pas de MySQL requis) :
```powershell
.\mvnw.cmd "-Dtest=ClassementServiceTest" test
```

`mvnw.cmd test` exécute également le test de chargement du contexte d'origine : MySQL doit être démarré.

## 4. Intégration avec le reste de l'équipe

Le service écoute sur `127.0.0.1:8082` par défaut. Les routes conservent les préfixes `/api/v1/competitions`, `/api/v1/defis`, `/api/v1/participations`. Le Gateway commun peut les router vers `http://localhost:8082` si exécuté sur la même machine. Pour un port différent, utiliser `MS2_PORT`.

Limites volontaires de cette édition :
- Pas d'authentification ni contrôle des rôles ; développement local uniquement. Ne pas exposer ce service non sécurisé sur Internet ou sur le réseau sans protection.
- `evaluationRef` et `userId` sont conservés pour compatibilité des DTO et de la base, mais non vérifiés à distance. L'endpoint de vérification de MS4 est retiré.
- La validation du score et la pénalité sont enregistrées localement, sans événement envoyé à MS5/MS6.
- Le format équipe reste indisponible à l'ouverture, conformément à la règle métier d'origine.
- CORS n'est pas ajouté : utiliser le Gateway commun ou un proxy de développement Angular si le frontend est sur une autre origine.

Le collègue peut ajouter ses intégrations communes plus tard sans devoir recréer le modèle de données et les règles métier.
