# SkillForge - MS5 Certifications et Portfolio

> Local integration uses the unauthenticated setup described in [BackEnd README](../../README.md). Older authentication examples below are historical.

Microservice individuel du projet AWD 2026-2027. Il couvre Portfolio, Realisation, Preuve et Certificat, les règles d'éligibilité versionnées et les points d'intégration MS4/MS6 décrits dans le guide MS5.

## Lancement

Prérequis : Java 21, Maven 3.9+ et MySQL ou MariaDB sur localhost:3306.

Depuis ce dossier :

```powershell
mvn spring-boot:run
```

Par défaut, MS5 utilise la base MySQL certifications_db, avec root et un mot de passe vide. En cas de besoin, définir DB_HOST, DB_PORT, DB_NAME, DB_USERNAME et DB_PASSWORD, ou surcharger entièrement DB_URL. Les données du mode H2 en mémoire ne sont pas migrées automatiquement.

API `http://localhost:8085`; Swagger `http://localhost:8085/swagger-ui.html`; santé `http://localhost:8085/actuator/health`. Eureka est activé par défaut et MS5 s'enregistre sous le nom `ms5-certifications` auprès de `http://localhost:8761/eureka`. Si le serveur Eureka du groupe est sur une autre machine, définir `EUREKA_URL` avec son adresse (par exemple `http://192.168.1.20:8761/eureka`). RabbitMQ et son contrôle de santé restent désactivés par défaut pour la validation locale. Activez `RABBIT_PUBLISH_ENABLED`, `RABBIT_CONSUMER_ENABLED` et, si besoin, `RABBIT_HEALTH_ENABLED` lorsque RabbitMQ est disponible.

## Routes principales

| Méthode | Route | Fonction |
|---|---|---|
| POST/GET | `/api/v1/portfolios` | Créer/lister les portfolios du compte |
| GET/PATCH/DELETE | `/api/v1/portfolios/{id}` | Lire, changer la visibilité, supprimer un brouillon |
| POST | `/api/v1/portfolios/{id}/publication` | Publier un portfolio (extension) |
| POST/GET | `/api/v1/realisations` | Créer/lister les réalisations du compte |
| GET/PATCH/DELETE | `/api/v1/realisations/{id}` | Lire, modifier ou supprimer un brouillon |
| POST | `/api/v1/realisations/{id}/publication` | Publier une réalisation (extension) |
| POST | `/api/v1/preuves` | Ajouter une preuve (extension) |
| GET | `/api/v1/preuves/realisations/{id}` | Lister les preuves associées |
| DELETE | `/api/v1/preuves/{id}` | Supprimer une preuve |
| POST | `/api/v1/certificats/eligibilite` | Évaluer la version active et retourner les motifs |
| POST | `/api/v1/certificats/emission` | Émettre si l'éligibilité est confirmée (extension) |
| GET | `/api/v1/certificats/verifier/{code}` | Vérifier publiquement le statut, avec réponse minimale |
| GET | `/api/v1/certificats` | Lister les certificats du compte |
| PATCH | `/api/v1/certificats/{id}/revocation` | Révoquer (extension) |
| POST | `/api/v1/certificats/regles` | Créer la prochaine version d'une règle (extension) |

Codes usuels : `200`, `201`, `204`, `400`, `401`, `403`, `404`, `409`, `503`. Les contrôleurs utilisent des DTO et ne renvoient pas directement les entités JPA.

## Démonstration locale

Sans Keycloak, fournir un UUID stable dans l'en-tête `X-User-Id` :

```http
X-User-Id: 7484fc56-c79a-4bc0-9fae-981566f32fe1
```

Créer un portfolio : `POST /api/v1/portfolios` avec `{ "visibilite": "PRIVEE" }`.

Créer une réalisation : `POST /api/v1/realisations` avec `{ "portfolioId": "UUID_PORTFOLIO", "sourceRef": "formation:java-basics", "type": "FORMATION" }`.

Ajouter une preuve : `POST /api/v1/preuves` avec `{ "realisationId": "UUID_REALISATION", "lien": "https://storage.example/preuve.pdf", "empreinte": "64 caractères hexadécimaux SHA-256" }`.

Contrôler l'éligibilité : `POST /api/v1/certificats/eligibilite` avec `{ "portfolioId": "UUID_PORTFOLIO", "typeCertification": "JAVA", "resultatIds": ["UUID_RESULTAT_MS4"] }`. Pour un essai complet, MS4 doit être accessible et confirmer le résultat.

L'émission suit le même schéma que l'éligibilité, sur `/api/v1/certificats/emission`. Copier le `code` renvoyé et l'utiliser pour vérifier le statut. Pour révoquer en mode local, fournir le même en-tête propriétaire et `{ "motif": "motif documenté" }`.

Les preuves ne téléversent pas le fichier : MS5 valide le format de l'empreinte fournie, mais ne recalcule pas l'empreinte depuis le contenu. Le stockage de fichier et la vérification cryptographique doivent être raccordés au stockage choisi par l'équipe. Un hash seul ne démontre ni l'identité de l'auteur ni la validité pédagogique.

## Hypothèses à valider avec le groupe

Les documents indiquent que ports, nom Eureka, rôles et claims Keycloak, nom de queue RabbitMQ, exchange/routing key, JSON des événements et DTO de MS4 doivent être coordonnés. Les valeurs dans ce projet sont des valeurs de démarrage configurables, pas des conventions communes adoptées.

- **MS4** : OpenFeign appelle `GET /internal/v1/resultats/{id}/verification` sur `ms4-evaluations`. Ajuster `MS4_BASE_URL` (si Eureka n'est pas utilisé) et le record `ResultatVerificationResponse` au contrat réel.
- **RabbitMQ entrant** : la consommation d'`AssessmentValidated` est désactivée. Confirmer schéma, routing key, queue et DLQ avec le groupe, puis régler `RABBIT_CONSUMER_ENABLED=true` et `MS5_RESULTS_QUEUE`.
- **RabbitMQ sortant** : `CertificateIssued` est enregistré en Outbox dans la transaction SQL et envoyé ensuite. Activer `RABBIT_PUBLISH_ENABLED=true` après accord avec MS6 sur `CERTIFICATE_EXCHANGE`, `CERTIFICATE_ROUTING_KEY` et le payload.
- La page 14 du support de conception cite résultats, défis et ateliers pour MS5; la matrice de la page 16 ne nomme que les résultats, et le guide demande de valider avec MS2/MS3 avant d'ajouter leurs événements. Les événements `ChallengeCompleted` et `WorkshopCompleted` ne sont pas consommés ici avant clarification.
- **Keycloak** : mode sécurisé via `SECURITY_ENABLED=true`, profil `secured` et `KEYCLOAK_ISSUER_URI`. Le code attend un claim `userId` contenant un UUID, ou un `sub` UUID, et le rôle `CERTIFIER` pour émission/révocation/règles. Ajuster le convertisseur aux claims du realm commun.
- **Règles** : en l'absence de critères dans la présentation, la règle initiale locale exige 1 preuve et 1 résultat MS4 validé par type. Changer avec `DEFAULT_REQUIRED_PROOFS` / `DEFAULT_REQUIRED_ASSESSMENTS` ou créer une version par l'API. Aucun seuil de note arbitraire n'est imposé. Le modèle local n'autorise qu'un certificat par portfolio et type sur tout son historique; confirmer la règle de réémission après révocation.
- Le port local est 8085, Java 21 et Eureka est désactivé par défaut. Adapter ces valeurs et la Gateway au dépôt commun.

`DDL_AUTO=update` convient uniquement au développement. Avant intégration finale, le groupe doit convenir d'une stratégie de migration de schéma et des valeurs de secrets.
