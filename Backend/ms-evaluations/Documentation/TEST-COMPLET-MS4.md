# 🧪 Guide de Test Complet - MS4 Évaluations

Guide étape par étape pour tester toutes les fonctionnalités de MS4.

---

## 📋 Prérequis

Avant de tester, assure-toi que :
- [ ] Docker Desktop est démarré
- [ ] Java 17+ installé (`java -version`)
- [ ] Postman installé (ou curl)

---

## 🚀 ÉTAPE 1 : Démarrer l'Infrastructure

### 1.1 Lancer les services Docker

```powershell
cd "c:\Users\ce pc\Desktop\tavaille\ms-evaluations\Documentation"
.\start-infrastructure.ps1
```

**Ce script démarre** :
- MySQL (port 3306) avec base `evaluations_db`
- RabbitMQ (port 5672 + Web UI 15672)
- Keycloak (port 8180)

### 1.2 Vérifier que tout fonctionne

```powershell
# Vérifier MySQL
docker ps | findstr mysql

# Vérifier RabbitMQ
# Ouvrir dans le navigateur : http://localhost:15672
# Login : guest / guest

# Vérifier Keycloak
# Ouvrir dans le navigateur : http://localhost:8180
# Login : admin / admin
```

**✅ Résultat attendu** : Les 3 conteneurs sont "Up" (état Running)

---

## 🔐 ÉTAPE 2 : Configurer Keycloak (Première fois uniquement)

### 2.1 Créer le Realm `skillforge`

1. Ouvrir http://localhost:8180
2. Login : `admin` / `admin`
3. Cliquer sur le dropdown "master" (en haut à gauche)
4. Cliquer sur **"Create Realm"**
5. Name : `skillforge`
6. **Enabled** : ON
7. Cliquer **Create**

### 2.2 Créer les Rôles

**Menu** : Realm roles → Create role

Créer ces 3 rôles :
1. **STUDENT**
2. **TEACHER**
3. **SERVICE** (optionnel pour l'instant)

### 2.3 Créer le Client `ms-evaluations`

1. **Menu** : Clients → Create client
2. **Client ID** : `ms-evaluations`
3. **Client authentication** : ON
4. Cliquer **Next**
5. Activer :
   - ✅ Standard flow
   - ✅ Direct access grants
   - ✅ Service accounts roles (si tu veux tester les endpoints internes)
6. Cliquer **Next** puis **Save**
7. Onglet **Settings** :
   - **Valid redirect URIs** : `http://localhost:8084/*`
   - **Web Origins** : `+`
   - Cliquer **Save**
8. Onglet **Credentials** :
   - **Copier le Client Secret** (tu en auras besoin !)

### 2.4 Créer les Utilisateurs de Test

#### Utilisateur TEACHER
1. **Menu** : Users → Add user
2. **Username** : `teacher1`
3. **Email verified** : ON
4. Cliquer **Create**
5. Onglet **Credentials** → Set password : `teacher123` (Temporary : OFF)
6. Onglet **Role mappings** → Assign role : Cocher **TEACHER** → Assign

#### Utilisateur STUDENT
1. **Menu** : Users → Add user
2. **Username** : `student1`
3. **Email verified** : ON
4. Cliquer **Create**
5. Onglet **Credentials** → Set password : `student123` (Temporary : OFF)
6. Onglet **Role mappings** → Assign role : Cocher **STUDENT** → Assign

**✅ Keycloak configuré !**

---

## 🗄️ ÉTAPE 3 : Vérifier la Base de Données MySQL

### 3.1 Connexion à MySQL

```bash
# Option 1 : Via Docker
docker exec -it mysql-skillforge mysql -uroot -proot

# Option 2 : Via MySQL Workbench ou DBeaver
# Host: localhost
# Port: 3306
# User: root
# Password: root
```

### 3.2 Vérifier la base de données

```sql
-- Lister les bases
SHOW DATABASES;

-- Utiliser la base MS4
USE evaluations_db;

-- Lister les tables (elles n'existent pas encore, Hibernate les créera au démarrage de MS4)
SHOW TABLES;
```

**⚠️ Note** : Les tables seront créées automatiquement par Hibernate quand MS4 démarre pour la première fois.

---

## 🚀 ÉTAPE 4 : Démarrer MS4

### 4.1 Depuis IntelliJ IDEA / Eclipse

1. Ouvrir le projet `ms-evaluations`
2. Trouver la classe : `src/main/java/com/skillforge/evaluations/EvaluationsApplication.java`
3. Clic droit → **Run 'EvaluationsApplication'**

### 4.2 Ou via Maven (si installé)

```bash
cd "c:\Users\ce pc\Desktop\tavaille\ms-evaluations"
mvn spring-boot:run
```

### 4.3 Vérifier les logs

**Logs à surveiller** :
```
✅ Started EvaluationsApplication in X.XXX seconds (JVM running for X.XXX)
✅ Tomcat started on port(s): 8084 (http)
✅ Hikari - Start completed
✅ HHH000400: Using dialect: org.hibernate.dialect.MySQLDialect
```

**Erreurs possibles** :
- ❌ `Connection refused to Keycloak` → Keycloak n'est pas démarré ou mauvais port
- ❌ `Connection refused to MySQL` → MySQL n'est pas démarré
- ❌ `Connection refused to RabbitMQ` → RabbitMQ n'est pas démarré (non bloquant)

### 4.4 Vérifier que MS4 est accessible

Ouvrir dans le navigateur : http://localhost:8084/swagger-ui.html

**✅ Résultat attendu** : Page Swagger UI s'affiche

---

## 🧪 ÉTAPE 5 : Tester avec Postman

### 5.1 Importer la Collection Postman

1. Ouvrir Postman
2. File → Import
3. Sélectionner : `Documentation/Postman-MS4-Keycloak.json`
4. **Variables** à configurer :
   - `keycloak_url` : http://localhost:8180
   - `ms4_url` : http://localhost:8084
   - `client_id` : ms-evaluations
   - `client_secret` : **COLLER TON SECRET ICI** (celui copié depuis Keycloak)

### 5.2 Obtenir un Token TEACHER

1. Dossier **"1. Authentification Keycloak"**
2. Requête : **"Get TEACHER Token"**
3. Cliquer **Send**
4. **Résultat attendu** : 200 OK avec JSON :
   ```json
   {
     "access_token": "eyJhbGciOiJSUzI1NiIsInR5cC...",
     "expires_in": 300,
     "token_type": "Bearer"
   }
   ```
5. ✅ Le token est **automatiquement sauvegardé** dans la variable `teacher_token`

### 5.3 Créer une Évaluation (TEACHER)

1. Dossier **"2. Evaluations (Public API)"**
2. Requête : **"Create Evaluation (TEACHER only)"**
3. Body (déjà pré-rempli) :
   ```json
   {
     "titre": "Java Basics",
     "description": "Evaluation de base en Java",
     "formationRef": "123e4567-e89b-12d3-a456-426614174000",
     "dureeMinutes": 60,
     "scoreMinimum": 70.0
   }
   ```
4. Cliquer **Send**
5. **Résultat attendu** : 201 Created
   ```json
   {
     "id": "uuid-de-evaluation",
     "titre": "Java Basics",
     "statut": "BROUILLON",
     "scoreMinimum": 70.0,
     ...
   }
   ```
6. **COPIER L'ID** de l'évaluation (tu en auras besoin)

### 5.4 Vérifier dans MySQL

```sql
USE evaluations_db;

-- Voir les tables créées par Hibernate
SHOW TABLES;
-- Résultat : evaluation, question, tentative, tentative_reponses

-- Voir l'évaluation créée
SELECT * FROM evaluation;
```

**✅ Résultat** : Tu dois voir 1 ligne avec titre "Java Basics" et statut "BROUILLON"

---

## 🧪 ÉTAPE 6 : Tester les Algorithmes Avancés

### 6.1 Ajouter des Questions à l'Évaluation

**Via Swagger UI** : http://localhost:8084/swagger-ui.html

1. Section **"question-controller"**
2. **POST /api/v1/questions**
3. Cliquer **"Try it out"**
4. Authorization : `Bearer YOUR_TEACHER_TOKEN`
5. Body :
   ```json
   {
     "evaluationId": "COLLER_ID_EVALUATION",
     "enonce": "Qu'est-ce que Java ?",
     "bonneReponse": "A",
     "choixA": "Un langage de programmation",
     "choixB": "Un café",
     "choixC": "Un framework",
     "choixD": "Une base de données",
     "ordre": 1,
     "points": 10.0
   }
   ```
6. Cliquer **Execute**
7. **Résultat attendu** : 201 Created

**Ajouter une 2ème question** (ordre: 2, points: 10.0, bonneReponse: "B")

### 6.2 Publier l'Évaluation

1. **PATCH /api/v1/evaluations/{id}**
2. Body :
   ```json
   {
     "statut": "PUBLIEE"
   }
   ```
3. **Résultat** : statut passe de BROUILLON → PUBLIEE

---

## 🎓 ÉTAPE 7 : Tester en tant qu'ÉTUDIANT

### 7.1 Obtenir un Token STUDENT

1. Postman → Requête **"Get STUDENT Token"**
2. Cliquer **Send**
3. ✅ Token sauvegardé dans `student_token`

### 7.2 Consulter les Évaluations (STUDENT peut lire)

1. Requête **"Get All Evaluations (TEACHER or STUDENT)"**
2. Changer le token dans Authorization : `{{student_token}}`
3. Cliquer **Send**
4. **Résultat attendu** : 200 OK avec liste des évaluations

### 7.3 Générer un Questionnaire (ALGORITHME AVANCÉ 1)

1. Requête : **"Generate Questionnaire (STUDENT only)"**
2. URL : `POST /api/v1/evaluations/{evaluationId}/generer`
3. Remplacer `{evaluationId}` par l'ID de ton évaluation
4. Authorization : `{{student_token}}`
5. Cliquer **Send**
6. **Résultat attendu** : 201 Created
   ```json
   {
     "tentativeId": "uuid-tentative",
     "evaluationId": "uuid-evaluation",
     "questions": [
       {
         "id": "uuid-question",
         "enonce": "Qu'est-ce que Java ?",
         "choixA": "Un langage de programmation",
         "bonneReponse": null  ← PAS DE BONNE RÉPONSE (sécurité)
       }
     ]
   }
   ```
7. **COPIER le tentativeId**

**✅ Algorithme Avancé 1 testé** : Questions retournées SANS bonnes réponses !

### 7.4 Soumettre des Réponses

1. Requête : **"Submit Answers"**
2. URL : `POST /api/v1/tentatives/{tentativeId}/soumettre`
3. Remplacer `{tentativeId}`
4. Body :
   ```json
   {
     "reponses": {
       "uuid-question-1": "A",
       "uuid-question-2": "B"
     }
   }
   ```
5. Cliquer **Send**
6. **Résultat** : 200 OK

### 7.5 Corriger la Tentative (ALGORITHME AVANCÉ 2 + RabbitMQ)

1. Requête : **"Correct Attempt (triggers RabbitMQ if VALIDEE)"**
2. URL : `POST /api/v1/tentatives/{tentativeId}/corriger`
3. Remplacer `{tentativeId}`
4. Cliquer **Send**
5. **Résultat attendu** : 200 OK
   ```json
   {
     "id": "uuid-tentative",
     "score": 100.0,
     "statut": "VALIDEE",  ← Si score >= 70
     "dateFin": "2024-01-15T10:30:00"
   }
   ```

**✅ Algorithme Avancé 2 testé** : Score calculé automatiquement !

### 7.6 Vérifier l'Événement RabbitMQ (Si demo mode activé)

**Dans les logs MS4**, chercher :
```
✅ AssessmentValidated published: tentativeId=..., score=100.0/70.0
📬 [DEMO] Received AssessmentValidated: eventId=...
   → MS5 simulated: Update certification status
   → MS6 simulated: Send congratulations email
```

**Dans RabbitMQ Web UI** : http://localhost:15672
1. Onglet **Exchanges**
2. Chercher : `skillforge.events` ✅
3. Onglet **Queues**
4. Chercher : `ms4.assessment.validated.demo` (1 message)

**✅ RabbitMQ testé** : Événement publié et consommé !

---

## 🔐 ÉTAPE 8 : Tester la Sécurité Keycloak

### 8.1 Test : STUDENT essaie de créer une évaluation (doit échouer)

1. Requête : **"Create Evaluation (TEACHER only)"**
2. Changer Authorization : `{{student_token}}` (au lieu de teacher_token)
3. Cliquer **Send**
4. **Résultat attendu** : 403 Forbidden
   ```json
   {
     "error": "Access Denied"
   }
   ```

**✅ Sécurité testée** : STUDENT ne peut pas créer d'évaluation !

### 8.2 Test : Sans token (doit échouer)

1. Même requête
2. Supprimer le header `Authorization`
3. Cliquer **Send**
4. **Résultat attendu** : 401 Unauthorized

**✅ Authentification testée** : Endpoints protégés !

---

## 🔗 ÉTAPE 9 : Tester les Endpoints Internes (Optionnel)

### 9.1 Obtenir un Token SERVICE (Client Credentials)

1. Postman → Requête **"Get SERVICE Token"**
2. Cliquer **Send**
3. ✅ Token sauvegardé dans `service_token`

### 9.2 Appeler un Endpoint Interne

1. Requête : **"Get Evaluation Statut (MS2 usage)"**
2. URL : `GET /internal/v1/evaluations/{evaluationId}/statut`
3. Authorization : `{{service_token}}`
4. Cliquer **Send**
5. **Résultat attendu** : 200 OK
   ```json
   {
     "id": "uuid",
     "titre": "Java Basics",
     "statut": "PUBLIEE",
     "scoreMinimum": 70.0,
     "nombreQuestions": 2
   }
   ```

### 9.3 Test négatif : STUDENT essaie d'accéder (doit échouer)

1. Même requête
2. Authorization : `{{student_token}}`
3. **Résultat attendu** : 403 Forbidden

**✅ Endpoints internes testés** : Accessible uniquement avec rôle SERVICE !

---

## ✅ Checklist de Test Complète

- [ ] Infrastructure démarrée (MySQL, RabbitMQ, Keycloak)
- [ ] Keycloak configuré (realm, client, users, roles)
- [ ] MS4 démarre sans erreur (port 8084)
- [ ] Swagger UI accessible
- [ ] Tables MySQL créées automatiquement
- [ ] Token TEACHER obtenu
- [ ] Évaluation créée (POST /evaluations) → 201
- [ ] Questions ajoutées → 201
- [ ] Évaluation publiée (BROUILLON → PUBLIEE)
- [ ] Token STUDENT obtenu
- [ ] Questionnaire généré (sans bonnes réponses) → 201
- [ ] Réponses soumises → 200
- [ ] Tentative corrigée (score calculé) → 200
- [ ] Événement RabbitMQ publié (logs MS4)
- [ ] Événement RabbitMQ reçu (demo listener)
- [ ] STUDENT ne peut pas créer évaluation → 403
- [ ] Sans token → 401
- [ ] Endpoint interne accessible avec SERVICE → 200
- [ ] Endpoint interne bloqué pour STUDENT → 403

---

## 🎉 Félicitations !

Tu as testé :
- ✅ CRUD Évaluations
- ✅ Algorithme Avancé 1 (Génération questionnaire sans bonnes réponses)
- ✅ Algorithme Avancé 2 (Correction automatique + calcul score)
- ✅ Communication RabbitMQ asynchrone
- ✅ Sécurité Keycloak OAuth2 (STUDENT, TEACHER, SERVICE)
- ✅ Endpoints internes (REST synchrone)

---

## 🐛 Problèmes Courants

**MS4 ne démarre pas ?**  
→ Voir `TROUBLESHOOTING.md`

**401 Unauthorized ?**  
→ Token expiré (durée 5 min), regénérer

**403 Forbidden ?**  
→ Mauvais rôle dans le token, vérifier sur https://jwt.io

**RabbitMQ connection refused ?**  
→ MS4 continue de fonctionner, mais événements non publiés

---

**🚀 MS4-Évaluations 100% fonctionnel !**
