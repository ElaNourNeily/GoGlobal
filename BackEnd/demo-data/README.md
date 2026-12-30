# Jeu de données SkillForge — démonstration locale

Données fictives de démonstration, ajoutées via les API sécurisées le 30 décembre 2026. Les utilisateurs existants, les formations précédentes et les files RabbitMQ existantes ont été conservés.

## Parcours

- Spring Boot — APIs REST et persistance (Backend Java)
- Angular — Interfaces web et intégration API (Frontend TypeScript)
- Microservices — Événements et sécurité distribuée (Architecture)
- Git et Docker — Collaboration et déploiement (DevOps)

4 formations publiées, 8 modules, 13 ressources pointant vers la documentation officielle, 4 évaluations publiées, 12 questions.
Le cours microservices nécessite le cours Spring Boot.

Sources pédagogiques : https://spring.io/guides/gs/rest-service/ · https://angular.dev/tutorials/learn-angular · https://www.rabbitmq.com/docs/exchanges · https://www.keycloak.org/securing-apps/javascript-adapter · https://git-scm.com/docs/gittutorial · https://docs.docker.com/compose/gettingstarted/

## Défis

- CodeSprint Backend — API REST & JPA : en cours, 2 défis, classements calculés.
- Angular UI Challenge — Dashboard interactif : ouverte, 2 défis.
- Distributed Systems Cup — RabbitMQ & Keycloak : ouverte, 2 défis.

Classement CodeSprint : Amina (94 pts), Sarra (91 pts), Ilyes (86 pts).
Ces scores sont des exemples fictifs soumis via les API de participation; ils ne représentent pas des résultats académiques réels.

## Ateliers

- Lab Spring Boot — API REST avec MySQL : 31/12 à 09:00
- Atelier Angular — Interface responsive et formulaires : 31/12 à 14:00
- Lab Microservices — Observer les événements RabbitMQ : 01/01 à 10:00
- Atelier DevOps — Git et Docker Compose : 01/01 à 14:00

Les quatre créneaux sont réellement planifiés, avec trois salles de démonstration et six réservations de profils fictifs.

## Profils à utiliser

| Utilisateur | Parcours | Quiz principal | Résultat | Score CodeSprint |
|---|---|---|---|---|
| demo.amina | Backend Java | Spring Boot | 100 % | 94 |
| demo.ilyes | Frontend Angular | Angular | 100 % | 86 |
| demo.sarra | Architecture / DevOps | Microservices | 100 % | 91 |

Chaque profil a deux tentatives validées (une à 100 %, une à 66,67 %), un portfolio public, deux réalisations, une preuve téléchargeable et un certificat explicitement nommé DEMO. Les empreintes SHA-256 des fichiers hébergés ont été vérifiées. Les mots de passe ont été transmis à Yassine dans sa conversation privée, pas dans le dépôt.

Pour montrer le portfolio, connectez-vous avec le profil correspondant : les APIs de portefeuille sont limitées aux données de l'utilisateur connecté.

## Démonstration technique

- Angular : http://localhost:4200
- RabbitMQ : http://localhost:15672
- Eureka : http://localhost:8761
- Keycloak : http://localhost:8080

RabbitMQ : les 4 nouvelles publications de formation, 3 validations de défi et 6 validations d'évaluation ont généré des événements. Les files MS3 formations et MS5 challenges/results ont 0 message en attente et des consommateurs actifs après livraison. La file de trace peut être consultée sans retirer les messages des files métier.

Voir ../rabbitmq-demo.md et ../keycloak/README.md pour le démarrage et la configuration.
