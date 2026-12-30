# SkillForge — Angular frontend

Application Angular 21 (standalone) pour la plateforme pédagogique SkillForge.

## Démarrage local

Depuis `C:\Users\magya\Desktop\web\FrontEnd` :

```powershell
npm.cmd install
npm.cmd start
```

Ouvrir [http://localhost:4200](http://localhost:4200). Si Keycloak ou les services ne sont
pas démarrés, les démarrer selon `../BackEnd/keycloak/README.md` et
`../BackEnd/rabbitmq-demo.md`.

| Composant | Adresse |
|---|---|
| Angular | http://localhost:4200 |
| Keycloak | http://localhost:8080 |
| API Gateway | http://localhost:8086 |
| Eureka | http://localhost:8761 |
| RabbitMQ management | http://localhost:15672 |

## Authentification

- Realm Keycloak : `Skill-Forge`
- Client public : `skillforge-web`
- Authorization Code + PKCE S256, access tokens gardés en mémoire.
- Audience API : `API Gateway`. Le gateway validate les JWT.
- Rafraîchissement du token avant les requêtes, en-tête Authorization: Bearer.
- Utilisez le compte démo étudiant ou enseignant déjà créé dans le realm. Aucune
  information d'identification n'est enregistrée dans le code.

Le rôle `STUDENT` permet de consulter les formations publiées, participer aux défis,
réserver une place, passer les évaluations et gérer son portfolio.
`TEACHER` gère les formations, modules, ressources, prérequis et évaluations.
`ORGANIZER` gère compétitions et défis ; `WORKSHOP_MANAGER` gère ateliers, salles,
planification et présences ; `CERTIFIER` permet les actions d'émission et de révocation
conformes au périmètre de l'API actuelle. `ADMIN` autorise les interfaces métier.

L'interface applique les rôles pour les actions et la navigation, mais ne remplace
pas une règle d'autorisation côté serveur. La sécurisation JWT de chaque microservice
reste à compléter, et les APIs internes exposées directement doivent rester locales.

## Modules disponibles

- Dashboard : état réel et compteurs MS1–MS5.
- MS1 : formations, modules, ressources, prérequis, publication, impact, versions, parcours.
- MS2 : compétitions, défis, inscriptions, démarrage/soumission, score et classement.
- MS3 : ateliers, réservations, salles, planification et présences.
- MS4 : évaluations, questions, tentatives, questionnaire interactif et correction.
- MS5 : portfolios, réalisations, preuves, éligibilité, consultation et vérification de certificats.
- MS6 : reporté à la demande du propriétaire; aucune route fictive utilisée.

Les listes, validations et actions appellent les véritables APIs, sans données simulées.
Quand une ressource est vide, le frontend affiche son état vide réel. Les formulaires
appliquent les validations du backend et affichent ses erreurs. Certaines actions métier
nécessitent des données préalables (ex. une formation publiée avant un atelier).

## Vérification

```powershell
npm.cmd run build
npm.cmd test -- --watch=false
```

La connexion étudiant et enseignant, la lecture des modules de formation et les cinq
services ont été vérifiés en direct via navigateur. Un brouillon
`DEMO Angular - Introduction aux microservices` a été créé depuis le formulaire enseignant
pour confirmer l'écriture authentifiée. L'interface est responsive et en français.


## Inscription des étudiants

Depuis la page d'accueil, cliquez sur **Créer un compte étudiant**. Le navigateur
ouvre le formulaire d'inscription sécurisé de Keycloak (thème SkillForge).
Après inscription, le nouveau compte reçoit le rôle STUDENT automatiquement.
Les rôles métier de gestion doivent être attribués par un administrateur Keycloak.
