# Dockerisation du MS1 Catalogue

Guide pas à pas, aligné sur le cours **Docker & Microservices** (Atelier 1 : Dockerfile, build, run, Docker Hub ;
Atelier 2 : Docker Compose). Les commandes sont à lancer dans un terminal **à la racine du projet** (le dossier qui contient
`pom.xml`).

## 0. Ce que Docker apporte (à dire au prof)

* **Environnement normalisé** : l'image embarque Java 21 et le jar, le service se comporte pareil partout.
* **Portabilité** : la même image tourne sur le PC, sur KillerCoda ou sur un serveur.
* **Une commande pour toute la stack** : `docker compose up -d --build` démarre MySQL, RabbitMQ, Keycloak, Eureka et le MS1.
* Dans un conteneur, `localhost` désigne le conteneur lui-même : les services s'appellent par leur **nom** (`mysql`, `rabbitmq`,
  `keycloak`, `eureka-server`). C'est la « règle critique » du cours.

## 1. Installer Docker Desktop (Windows)

1. Télécharger **Docker Desktop** sur https://www.docker.com/products/docker-desktop/ et l'installer (laisser « Use WSL 2 » coché).
2. Redémarrer le PC si l'installateur le demande, puis **lancer Docker Desktop** et attendre « Engine running » (baleine verte, en bas à gauche).
3. Vérifier dans un terminal :
   ```
   docker --version
   docker compose version
   docker run hello-world
   ```
   Le message « Hello from Docker! » confirme que tout fonctionne.

## 2. Libérer les ports du PC

Docker publie les ports des conteneurs sur le PC. Si un programme occupe déjà le même port, le conteneur ne démarre pas.

| Port | Occupé par | Solution |
|---|---|---|
| 3306 | XAMPP (MySQL) | aucune : le compose utilise **3307** côté PC |
| 5672 / 15672 | service Windows RabbitMQ | cmd administrateur : `net stop RabbitMQ` |
| 8080 | Keycloak lancé avec `kc.bat` | fermer la fenêtre de `kc.bat` |
| 8090 | `CatalogueApplication` dans IntelliJ | arrêter l'application (carré rouge) |

Pour changer un port sans toucher au compose : copier `.env.example` en `.env` et modifier la valeur.

## 3. Atelier 1 : un microservice = une image

### 3.1 Le Dockerfile (déjà dans le projet)

```
FROM maven:3.9-eclipse-temurin-21 AS build     # étape 1 : Maven construit le .jar
...
FROM eclipse-temurin:21-jre                    # étape 2 : image finale, seulement Java + le jar
EXPOSE 8090                                    # port interne du MS
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
```

Différence avec l'atelier : le cours copie un jar déjà construit (`ADD target/*.jar`). Ici le build **multi-étapes** exécute
Maven *dans* Docker, donc aucun `mvn package` préalable n'est nécessaire et l'image finale reste légère.
(Le jar se construit aussi à la main : `mvn clean package -DskipTests` produit `target/ms-catalogue.jar`.)

### 3.2 Construire l'image

```
docker build -t ms-catalogue:v1.0 .
docker images
```
`-t` donne le nom et le tag de l'image, `.` désigne le Dockerfile du dossier courant. Le premier build est long (téléchargement de Maven et des
dépendances), les suivants utilisent le cache.

### 3.3 Démarrer un conteneur à la main

Le MS a besoin de MySQL et de RabbitMQ. Sans Compose, il faut créer un réseau et lancer chaque conteneur :

```
docker network create skillforge-net
docker run -d --name mysql --network skillforge-net -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=catalogue_db mysql:8.4
docker run -d --name rabbitmq --network skillforge-net rabbitmq:3-management
docker run -d --name ms-catalogue --network skillforge-net -p 8090:8090 ^
  -e DB_URL="jdbc:mysql://mysql:3306/catalogue_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" ^
  -e DB_PASSWORD=root -e RABBITMQ_HOST=rabbitmq -e EUREKA_ENABLED=false -e SEED_DATA=true ^
  ms-catalogue:v1.0
docker ps
docker logs -f ms-catalogue
```
(`^` est le retour à la ligne de cmd Windows ; dans PowerShell on utilise `` ` `` ; sous Linux `\`.)
Quand les logs affichent `Started CatalogueApplication`, ouvrir http://localhost:8090/swagger-ui.html.

Explication à donner : `-p 8090:8090` = port du PC : port interne du conteneur ; `--name` nomme le conteneur ; `-d` le lance en arrière-plan.
Cette liste de commandes montre pourquoi on passe ensuite à **Docker Compose** (« trop de `docker run` », cours page 15).

Nettoyage : `docker rm -f ms-catalogue rabbitmq mysql` puis `docker network rm skillforge-net`.

### 3.4 Publier sur Docker Hub

1. Créer un compte sur https://hub.docker.com et repérer son nom d'utilisateur.
2. ```
   docker login
   docker tag ms-catalogue:v1.0 <utilisateur>/ms-catalogue:v1.0
   docker push <utilisateur>/ms-catalogue:v1.0
   ```
   Docker Hub attend le format `utilisateur/dépôt:tag`. Le tag versionne l'image (`v1.0`, `v1.1`, `latest`).

### 3.5 Tester l'image dans le cloud (KillerCoda)

La machine cloud ne possède pas vos images locales : elle les télécharge depuis Docker Hub.
```
docker pull <utilisateur>/ms-catalogue:v1.0
docker run -d -p 8090:8090 --name catalogue1 <utilisateur>/ms-catalogue:v1.0
docker ps
```
Sans MySQL, ce conteneur seul ne démarre pas : pour tester le MS complet dans le cloud, utiliser le compose de l'atelier 2 (§ 4.5).

## 4. Atelier 2 : toute la stack avec Docker Compose

### 4.1 Les services du `docker-compose.yml`

| Service | Image | Port PC | Rôle |
|---|---|---|---|
| `mysql` | `mysql:8.4` | 3307 | base `catalogue_db`, volume persistant `catalogue_mysql` |
| `rabbitmq` | `rabbitmq:3-management` | 5672, 15672 | broker, console `guest` / `guest` |
| `keycloak` | construite depuis `keycloak/` | 8080 | realm SkillForge déjà importé (`admin` / `admin`) |
| `eureka-server` | construite depuis `eureka-server/` | 8761 | tableau de bord Eureka |
| `ms-catalogue` | construite depuis `.` | 8090 | le microservice |

Notions du cours utilisées : `build` (dossier du Dockerfile), `image`, `ports` (hôte:conteneur), `depends_on` avec
`condition: service_healthy` (le MS attend que MySQL, RabbitMQ et Eureka soient prêts), `environment`, `volumes`, `healthcheck`.

### 4.2 Lancer

```
docker compose up -d --build
docker compose ps
docker compose logs -f ms-catalogue
```
Attendre que `ms-catalogue` passe à **healthy** (environ 1 à 2 minutes au premier démarrage).

### 4.3 Vérifier, dans l'ordre du cours

1. **Tous les conteneurs sont UP** : `docker compose ps`.
2. **Eureka affiche le service** : http://localhost:8761 → `MS-CATALOGUE` avec le statut **UP**, port 8090.
3. **Le MS répond** : http://localhost:8090/actuator/health → `"status":"UP"`, puis Swagger : http://localhost:8090/swagger-ui.html.
4. **Keycloak valide les jetons** (PowerShell) :
   ```powershell
   $t = (Invoke-RestMethod -Method Post -Uri http://localhost:8080/realms/SkillForge/protocol/openid-connect/token -Body @{grant_type='password';client_id='apiGateway';client_secret='skillforge-dev-secret';username='teacher1';password='teacher1'}).access_token
   Invoke-RestMethod -Uri http://localhost:8090/api/v1/formations -Headers @{Authorization="Bearer $t"}
   ```
   Sans l'en-tête `Authorization`, la même requête renvoie **401**.
5. **RabbitMQ** : http://localhost:15672 → Exchanges → `skillforge.events` (déclaré par le MS à sa première connexion à RabbitMQ, au plus tard à la première publication). Publier une formation dans Swagger
   fait partir l'événement `formation.published` (outbox) ; créer une queue liée à l'exchange pour le lire (voir `docs/DEMO.md`).

### 4.4 Arrêter

```
docker compose down          # arrête et supprime les conteneurs (la base est conservée)
docker compose down -v       # supprime aussi le volume : la base repart de zéro
```

### 4.5 Version cloud (KillerCoda)

Comme dans le cours : en cloud on supprime les lignes `build:` et Compose télécharge les images depuis Docker Hub.
Le fichier `docker-compose.cloud.yml` est déjà préparé sans `build:`.

Sur le PC :
```
docker login
set DOCKERHUB_USER=<utilisateur>          (PowerShell : $env:DOCKERHUB_USER="<utilisateur>")
docker compose build
docker compose push
```
Dans KillerCoda :
```
export DOCKERHUB_USER=<utilisateur>
vi docker-compose.cloud.yml                 # coller le contenu du fichier
docker compose -f docker-compose.cloud.yml up -d
docker ps
```
Puis ouvrir les ports (Traffic / Ports) 8761 (Eureka), 8090 (Swagger) et 8080 (Keycloak).
Remarque : dans le cloud, l'adresse affichée dans le navigateur n'est plus `localhost` ; le jeton porte l'adresse utilisée pour le demander,
et le MS attend `http://localhost:8080/...` : pour les tests Swagger avec jeton, obtenir le jeton **depuis la machine cloud** avec `curl localhost:8080/...`.

## 5. Dépannage

| Symptôme | Cause probable | Solution |
|---|---|---|
| `port is already allocated` / `address already in use` | un programme du PC occupe le port | voir § 2, ou changer le port dans `.env` |
| `docker : The term 'docker' is not recognized` | Docker Desktop absent ou non lancé | l'installer / le démarrer (§ 1), rouvrir le terminal |
| `error during connect ... docker_engine` | moteur Docker arrêté | lancer Docker Desktop, attendre « Engine running » |
| `ms-catalogue` redémarre en boucle | MySQL pas encore prêt ou mauvais mot de passe | `docker compose logs ms-catalogue` ; vérifier `DB_PASSWORD=root` |
| 401 alors que le jeton est valide | l'adresse de Keycloak ne correspond pas à l'issuer | demander le jeton sur `http://localhost:8080` (même port que `KEYCLOAK_PORT`) |
| Eureka n'affiche pas `MS-CATALOGUE` | le MS démarre encore | attendre le statut `healthy` ; `docker compose logs eureka-server` |
| Changement de code non pris en compte | ancienne image | `docker compose up -d --build` |

## 6. Aide-mémoire des commandes

| Commande | Rôle |
|---|---|
| `docker build -t nom:tag .` | construire une image |
| `docker images` | lister les images |
| `docker run -d -p 8090:8090 --name x image` | lancer un conteneur |
| `docker ps` / `docker ps -a` | conteneurs en cours / tous |
| `docker logs -f x` | suivre les logs |
| `docker exec -it x sh` | ouvrir un shell dans le conteneur |
| `docker stop x` / `docker rm x` | arrêter / supprimer |
| `docker tag` / `docker push` | nommer / publier sur Docker Hub |
| `docker compose up -d --build` | construire et démarrer la stack |
| `docker compose ps` / `logs -f` | état / logs |
| `docker compose down` (`-v`) | arrêter (et effacer les données) |

## 7. Correspondance avec la grille

| Élément | Où |
|---|---|
| Docker compose (2 pts, équipe) | `docker-compose.yml`, `docker-compose.cloud.yml` ; le service `ms-catalogue` se copie tel quel dans le compose global d'équipe |
| Eureka (1 pt, équipe) | service `eureka-server` (démonstration) ; `ms-catalogue` s'y enregistre (`EUREKA_URL`) |
| Sécurité (1,5 pt, équipe) | service `keycloak` avec le realm importé |
| Git et documentation (1 pt, équipe) | ce guide, `README.md`, `docs/` |

**Dans le compose global d'équipe**, il suffit d'ajouter le bloc `ms-catalogue` (et de pointer `EUREKA_URL`, `KEYCLOAK_ISSUER_URI` et `RABBITMQ_HOST`
vers les services de l'équipe), et de retirer `eureka-server` / `keycloak` s'ils existent déjà.
