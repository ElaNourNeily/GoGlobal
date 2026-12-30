# MS5 — Démonstration du portfolio et de la certification

## Étudiant
1. Connectez-vous à Angular (http://localhost:4200) avec un profil de démonstration (demo.amina, demo.ilyes ou demo.sarra).
2. Ouvrez Portfolio MS5. Les compteurs indiquent les portfolios, réalisations, preuves et certificats.
3. Créez un portfolio privé; ajoutez une réalisation de type projet, formation, évaluation, compétition ou atelier.
4. Ajoutez une preuve : lien HTTP(S) + fichier original. Angular calcule le SHA-256 localement, sans téléverser le fichier. Vous pouvez comparer un fichier téléchargé avec l'empreinte.
5. Publiez la réalisation, puis publiez le portfolio et rendez-le public si vous souhaitez une certification.
6. Vérifiez votre éligibilité : MS5 compte les preuves de réalisations publiées et appelle MS4 via OpenFeign pour confirmer les résultats sélectionnés. Les évaluations, défis et ateliers synchronisés sont les événements réellement consommés par RabbitMQ.
7. Consultez Mes certificats et vérifiez le code unique.

## Certificateur / administrateur
Dans Espace certificateur, seuls les dossiers publics publiés et leurs réalisations publiées sont visibles. Examinez les preuves, la règle et les résultats; utilisez Examiner et certifier, Vérifier, puis Émettre le certificat. Le certificat est lié au propriétaire du portfolio, pas au certificateur. Les certificats actifs peuvent être révoqués avec un motif.

Règles actives : une nouvelle règle de même type crée une version supérieure et désactive la précédente. Chaque certificat conserve la version appliquée à son émission. Aucune attribution de rôle supplémentaire n'a été effectuée.

## API et sécurité
- GET /api/v1/portfolios/espace : dossier du propriétaire et acquisitions synchronisées.
- GET /api/v1/portfolios/revision : dossiers publics et publiés, accès CERTIFIER/ADMIN.
- POST /api/v1/portfolios/revision/eligibilite : vérification pour le propriétaire sélectionné.
- GET/POST /api/v1/certificats/regles : règles actives; écriture CERTIFIER/ADMIN.
- POST /api/v1/certificats/emission et PATCH /api/v1/certificats/{id}/revocation : CERTIFIER/ADMIN.
- Le MS5 valide lui-même le JWT Keycloak (émetteur, audience, signature) et ignore tout X-User-Id fourni par le client. Les autres microservices ne sont pas modifiés.
- Le certificat émis est placé dans l'outbox et publié via RabbitMQ (certificate.issued.v1). Les événements arrivent aussi dans la file de trace de démonstration si elle est disponible.
- L'empreinte enregistrée ne garantit pas à elle seule l'origine d'un fichier : le certificateur peut comparer le fichier original avec SHA-256.

Démarrage depuis ce dossier : `mvn spring-boot:run` (JDK 21), avec Keycloak, MySQL, RabbitMQ, Eureka et MS4 démarrés. Angular utilise la passerelle sur 8086.
