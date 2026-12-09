# 🧪 Guide de Test Complet MS4 avec Swagger UI

Guide étape par étape pour tester TOUTES les fonctionnalités de MS4-Évaluations avec Swagger UI.

---

## 🚀 ÉTAPE 1 : Démarrer l'Infrastructure

### 1.1 Démarrer MySQL, RabbitMQ, Keycloak

```powershell
cd "c:\Users\ce pc\Desktop\tavaille\ms-evaluations\Documentation"
.\start-infrastructure.ps1
```

**Vérifier que tout est UP** :
- MySQL : port 3306
- RabbitMQ : port 5672 (Web UI : http://localhost:15672)
- Keycloak : port 8180 (http://localhost:8180)

---

## 🔐 ÉTAPE 2 : Configurer Keycloak (Première fois uniquement)

### 2.1 Créer le Realm `skillforge`

1. Ouvrir http://localhost:8180
2. Login : `admin` / `admin`
3. Dropdown "master" → **Create Realm**
4. Name : `skillforge`
5. **Create**

### 2.2 Créer les Rôles

**Realm roles** → **Create role** (créer chacun) :
- `TEACHER`
- `STUDENT`

### 2.3 Créer le Client `ms-evaluations`

1. **Clients** → **Create client**
2. **Client ID** : `ms-evaluations`
3. **Client authentication** : ON
4. **Next** → Activer :
   - ✅ Standard flow
   - ✅ Direct access grants
5. **Next** → **Save**
6. Onglet **Settings** :
   - **Valid redirect URIs** : `http://localhost:8084/*`
   - **Web Origins** : `+`
   - **Save**
7. Onglet **Credentials** : **Copier le Client Secret**

### 2.4 Créer les Utilisateurs

#### Utilisateur TEACHER
1. **Users** → **Add user**
2. **Username** : `teacher1`
3. **Email verified** : ON
4. **Create**
5. Onglet **Credentials** → **Set password** : `teacher123` (Temporary : OFF)
6. Onglet **Role mappings** → **Assign role** → Cocher `TEACHER` → **Assign**

#### Utilisateur STUDENT
1. **Users** → **Add user**
2. **Username** : `student1`
3. **Email verified** : ON
4. **Create**
5. Onglet **Credentials** → **Set password** : `student123` (Temporary : OFF)
6. Onglet **Role mappings** → **Assign role** → Cocher `STUDENT` → **Assign**

---

## 🚀 ÉTAPE 3 : Démarrer MS4

Dans IntelliJ :
1. **Run** → `EvaluationsApplication`
2. Attendre le démarrage (logs : "Started EvaluationsApplication")

**Vérifier les logs** :
```
✅ Tomcat started on port(s): 8084 (http)
✅ Hikari - Start completed
✅ HHH000400: Using dialect: org.hibernate.dialect.MySQLDialect
✅ Hibernate: create table evaluation (...)
✅ Hibernate: create table question (... options JSON ...)
✅ Hibernate: create table tentative (... questions_ids JSON, reponses JSON ...)
```

---

## 🌐 ÉTAPE 4 : Ouvrir Swagger UI

**URL** : http://localhost:8084/swagger-ui.html

Tu devrais voir 4 sections :
1. **evaluation-controller**
2. **question-controller**
3. **tentative-controller**
4. **internal-evaluation-controller**

---

## 🔐 ÉTAPE 5 : Obtenir un Token JWT

### 5.1 Obtenir Token TEACHER

**Ouvrir un terminal PowerShell** :

```powershell
# Remplace YOUR_CLIENT_SECRET par le secret copié depuis Keycloak
$response = Invoke-RestMethod -Method POST -Uri "http://localhost:8180/realms/skillforge/protocol/openid-connect/token" -Body @{
    client_id = "ms-evaluations"
    client_secret = "YOUR_CLIENT_SECRET"
    grant_type = "password"
    username = "teacher1"
    password = "teacher123"
} -ContentType "application/x-www-form-urlencoded"

# Afficher le token
$response.access_token

# Copier le token pour l'utiliser dans Swagger
```

**Copier le token affiché** (commence par `eyJhbGciOiJSUzI1NiIsInR5cC...`)

### 5.2 Autoriser dans Swagger

1. Dans Swagger UI, cliquer sur **Authorize** (cadenas en haut à droite)
2. Dans le champ, coller : `Bearer YOUR_TOKEN_HERE`
3. Cliquer **Authorize** puis **Close**

---

## 🧪 ÉTAPE 6 : Tester les Endpoints (Ordre Logique)

### ✅ TEST 1 : Créer une Évaluation (TEACHER)

**Endpoint** : `POST /api/v1/evaluations`

1. Cliquer sur **evaluation-controller** → `POST /api/v1/evaluations`
2. Cliquer **Try it out**
3. **Request body** :

```json
{
  "titre": "Java Basics - Test Swagger",
  "description": "Évaluation de base en Java",
  "formationRef": "12345678-1234-1234-1234-123456789012",
  "statut": "BROUILLON",
  "dureeMinutes": 30,
  "scoreMinimum": 60.0
}
```

4. Cliquer **Execute**
5. **Vérifier la réponse** : `201 Created`

**Résultat attendu** :
```json
{
  "id": "uuid-de-evaluation",
  "titre": "Java Basics - Test Swagger",
  "statut": "BROUILLON",
  "scoreMinimum": 60.0,
  "createdAt": "2024-01-15T10:30:00",
  "updatedAt": "2024-01-15T10:30:00"
}
```

**📋 COPIER L'ID** de l'évaluation (tu en auras besoin pour les prochains tests)

---

### ✅ TEST 2 : Créer des Questions avec Options JSON

**Endpoint** : `POST /api/v1/questions`

#### Question 1

1. Cliquer sur **question-controller** → `POST /api/v1/questions`
2. **Try it out**
3. **Request body** (remplacer `EVALUATION_ID` par l'ID copié) :

```json
{
  "evaluationId": "EVALUATION_ID",
  "enonce": "Qu'est-ce que Java ?",
  "options": {
    "A": "Un langage de programmation",
    "B": "Un café",
    "C": "Un framework"
  },
  "bonneReponse": "A",
  "points": 10.0,
  "ordre": 1
}
```

4. **Execute**
5. **Vérifier** : `201 Created`

**📋 COPIER L'ID** de la question 1

#### Question 2

**Request body** :
```json
{
  "evaluationId": "EVALUATION_ID",
  "enonce": "JVM signifie ?",
  "options": {
    "A": "Java Validation Machine",
    "B": "Java Virtual Machine",
    "C": "Java Version Manager"
  },
  "bonneReponse": "B",
  "points": 10.0,
  "ordre": 2
}
```

**Execute** → `201 Created`

**📋 COPIER L'ID** de la question 2

#### Question 3

**Request body** :
```json
{
  "evaluationId": "EVALUATION_ID",
  "enonce": "Java est un langage compilé ?",
  "options": {
    "A": "Vrai",
    "B": "Faux"
  },
  "bonneReponse": "A",
  "points": 10.0,
  "ordre": 3
}
```

**Execute** → `201 Created`

---

### ✅ TEST 3 : Consulter les Questions (Vérifier options JSON)

**Endpoint** : `GET /api/v1/questions`

1. **question-controller** → `GET /api/v1/questions`
2. **Try it out** → **Execute**

**Résultat attendu** : Liste de 3 questions avec `options` au format JSON :
```json
[
  {
    "id": "uuid-question-1",
    "evaluationId": "uuid-evaluation",
    "enonce": "Qu'est-ce que Java ?",
    "options": {
      "A": "Un langage de programmation",
      "B": "Un café",
      "C": "Un framework"
    },
    "points": 10.0,
    "ordre": 1
  }
]
```

**✅ Vérifier** : Le champ `options` est un objet JSON (pas un array) et **bonneReponse n'est PAS exposé** (sécurité)

---

### ✅ TEST 4 : Publier l'Évaluation

**Endpoint** : `PATCH /api/v1/evaluations/{id}`

1. **evaluation-controller** → `PATCH /api/v1/evaluations/{id}`
2. **Try it out**
3. **id** : Coller l'ID de l'évaluation
4. **Request body** :

```json
{
  "statut": "PUBLIEE"
}
```

5. **Execute**

**Résultat** : `200 OK` avec `statut: "PUBLIEE"`

---

### 🔄 CHANGEMENT DE TOKEN : Obtenir Token STUDENT

Maintenant on va tester en tant qu'ÉTUDIANT. **Obtenir un nouveau token** :

```powershell
$response = Invoke-RestMethod -Method POST -Uri "http://localhost:8180/realms/skillforge/protocol/openid-connect/token" -Body @{
    client_id = "ms-evaluations"
    client_secret = "YOUR_CLIENT_SECRET"
    grant_type = "password"
    username = "student1"
    password = "student123"
} -ContentType "application/x-www-form-urlencoded"

$response.access_token
```

**Dans Swagger** : Cliquer **Authorize** → Remplacer par le nouveau token STUDENT

---

### ✅ TEST 5 : Consulter les Évaluations (STUDENT)

**Endpoint** : `GET /api/v1/evaluations`

1. **evaluation-controller** → `GET /api/v1/evaluations`
2. **Try it out** → **Execute**

**Résultat** : `200 OK` avec liste des évaluations

**✅ Vérifier** : STUDENT peut LIRE les évaluations

---

### ✅ TEST 6 : Test Négatif - STUDENT essaie de créer une évaluation (doit échouer)

**Endpoint** : `POST /api/v1/evaluations`

1. **evaluation-controller** → `POST /api/v1/evaluations`
2. **Try it out**
3. **Request body** :

```json
{
  "titre": "Test Student",
  "formationRef": "12345678-1234-1234-1234-123456789012",
  "statut": "BROUILLON",
  "dureeMinutes": 30,
  "scoreMinimum": 50.0
}
```

4. **Execute**

**Résultat attendu** : `403 Forbidden`

```json
{
  "error": "Forbidden",
  "message": "Access Denied"
}
```

**✅ Sécurité OK** : STUDENT ne peut PAS créer d'évaluation

---

### ✅ TEST 7 : Générer un Questionnaire (ALGORITHME AVANCÉ 1)

**Endpoint** : `POST /api/v1/evaluations/{id}/generer`

1. **evaluation-controller** → `POST /api/v1/evaluations/{id}/generer`
2. **Try it out**
3. **id** : Coller l'ID de l'évaluation
4. **Execute**

**Résultat attendu** : `201 Created`

```json
{
  "tentativeId": "uuid-tentative",
  "evaluationId": "uuid-evaluation",
  "questions": [
    {
      "id": "uuid-question-1",
      "enonce": "Qu'est-ce que Java ?",
      "options": {
        "A": "Un langage de programmation",
        "B": "Un café",
        "C": "Un framework"
      },
      "points": 10.0,
      "ordre": 1
    },
    {
      "id": "uuid-question-2",
      "enonce": "JVM signifie ?",
      "options": {
        "A": "Java Validation Machine",
        "B": "Java Virtual Machine",
        "C": "Java Version Manager"
      },
      "points": 10.0,
      "ordre": 2
    },
    {
      "id": "uuid-question-3",
      "enonce": "Java est un langage compilé ?",
      "options": {
        "A": "Vrai",
        "B": "Faux"
      },
      "points": 10.0,
      "ordre": 3
    }
  ]
}
```

**✅ VÉRIFICATIONS IMPORTANTES** :
- Les questions sont retournées **SANS bonneReponse** (sécurité)
- Les `options` sont au format JSON (objet, pas array)
- **COPIER le tentativeId** pour les prochains tests

**🗄️ Vérifier dans MySQL** (phpMyAdmin) :

```sql
USE evaluations_db;

-- Voir la tentative créée avec questions_ids JSON
SELECT 
    HEX(id) AS tentative_id,
    HEX(evaluation_id),
    HEX(user_id),
    questions_ids,
    statut
FROM tentative
ORDER BY date_debut DESC
LIMIT 1;
```

**Résultat attendu** :
```
| tentative_id | evaluation_id | user_id | questions_ids | statut |
|--------------|---------------|---------|---------------|--------|
| ... | ... | ... | ["uuid1","uuid2","uuid3"] | EN_COURS |
```

**✅ questions_ids est bien un tableau JSON** avec les 3 questions tirées

---

### ✅ TEST 8 : Soumettre des Réponses

**Endpoint** : `POST /api/v1/tentatives/{id}/soumettre`

1. **tentative-controller** → `POST /api/v1/tentatives/{id}/soumettre`
2. **Try it out**
3. **id** : Coller le `tentativeId`
4. **Request body** (utiliser les IDs des questions copiés) :

```json
{
  "reponses": {
    "QUESTION_1_ID": "A",
    "QUESTION_2_ID": "B",
    "QUESTION_3_ID": "A"
  }
}
```

**Exemple avec de vrais UUIDs** :
```json
{
  "reponses": {
    "12345678-1234-1234-1234-111111111111": "A",
    "12345678-1234-1234-1234-222222222222": "B",
    "12345678-1234-1234-1234-333333333333": "A"
  }
}
```

5. **Execute**

**Résultat** : `200 OK`

**🗄️ Vérifier dans MySQL** :

```sql
SELECT 
    HEX(id),
    reponses,
    JSON_LENGTH(reponses) AS nb_reponses
FROM tentative
WHERE HEX(id) = 'TENTATIVE_ID_HERE';
```

**Résultat attendu** :
```
| id | reponses | nb_reponses |
|----|----------|-------------|
| ... | {"uuid1":"A","uuid2":"B","uuid3":"A"} | 3 |
```

---

### ✅ TEST 9 : Corriger la Tentative (ALGORITHME AVANCÉ 2 + RabbitMQ)

**Endpoint** : `POST /api/v1/tentatives/{id}/corriger`

1. **tentative-controller** → `POST /api/v1/tentatives/{id}/corriger`
2. **Try it out**
3. **id** : Coller le `tentativeId`
4. **Execute**

**Résultat attendu** : `200 OK`

```json
{
  "id": "uuid-tentative",
  "evaluationId": "uuid-evaluation",
  "userId": "uuid-student",
  "reponses": {
    "uuid-q1": "A",
    "uuid-q2": "B",
    "uuid-q3": "A"
  },
  "score": 100.0,
  "statut": "VALIDEE",
  "dateDebut": "2024-01-15T10:30:00",
  "dateFin": "2024-01-15T10:35:00"
}
```

**Dans notre cas (réponses A, B, A) :**
- Question 1 : "A" = **Correct** ✅ (10 points)
- Question 2 : "B" = **Correct** ✅ (10 points)
- Question 3 : "A" = **Correct** ✅ (10 points)
- **Score total** : 30/30 = **100%**
- **Statut** : **VALIDEE** (car 100 >= 60)

**✅ VÉRIFICATIONS** :

#### Dans les Logs MS4 :
```
✅ AssessmentValidated published: tentativeId=..., userId=..., score=100.0/60.0
📬 [DEMO] Received AssessmentValidated: eventId=...
   → MS5 simulated: Update certification status for user ...
   → MS6 simulated: Send congratulations email to user ...
```

#### Dans RabbitMQ Web UI (http://localhost:15672) :
1. Onglet **Exchanges** → Chercher `skillforge.events` ✅
2. Onglet **Queues** → Chercher `ms4.assessment.validated.demo` → **1 message**

#### Dans MySQL :
```sql
SELECT 
    HEX(id),
    score,
    statut,
    date_debut,
    date_fin
FROM tentative
WHERE HEX(id) = 'TENTATIVE_ID_HERE';
```

**Résultat** :
```
| id | score | statut | date_debut | date_fin |
|----|-------|--------|------------|----------|
| ... | 100.00 | VALIDEE | 2024-01-15 10:30:00 | 2024-01-15 10:35:00 |
```

---

### ✅ TEST 10 : Test Validation Stricte - Réponse pour question NON tirée (doit échouer)

**But** : Vérifier que l'algorithme rejette une réponse pour une question qui n'était PAS dans `questions_ids`

1. **Générer une nouvelle tentative** : `POST /api/v1/evaluations/{id}/generer`
2. **Soumettre avec une question INVALIDE** :

```json
{
  "reponses": {
    "QUESTION_1_ID": "A",
    "QUESTION_2_ID": "B",
    "99999999-9999-9999-9999-999999999999": "X"
  }
}
```

3. **Corriger** : `POST /api/v1/tentatives/{id}/corriger`

**Résultat attendu** : `400 Bad Request`

```json
{
  "error": "Bad Request",
  "message": "Answer refers to question 99999999-9999-9999-9999-999999999999 which is not in this attempt's questions_ids"
}
```

**✅ Sécurité anti-fraude OK** : Impossible de répondre à des questions non tirées

---

## 🗄️ ÉTAPE 7 : Vérifier la Structure de la Base de Données

### Dans phpMyAdmin (http://localhost/phpmyadmin si installé) ou MySQL Workbench

```sql
USE evaluations_db;

-- 1. Vérifier qu'il n'y a QUE 3 tables
SHOW TABLES;
-- Résultat attendu : evaluation, question, tentative

-- 2. Vérifier la structure de question (avec JSON)
DESCRIBE question;
-- Vérifier : colonne "options" de type JSON
-- Vérifier : colonne "bonne_reponse" VARCHAR(500)

-- 3. Vérifier la structure de tentative (avec JSON)
DESCRIBE tentative;
-- Vérifier : colonne "questions_ids" de type JSON
-- Vérifier : colonne "reponses" de type JSON

-- 4. Voir le contenu de question avec options JSON
SELECT 
    HEX(id) AS id,
    enonce,
    bonne_reponse,
    options,
    JSON_EXTRACT(options, '$.A') AS option_A,
    JSON_EXTRACT(options, '$.B') AS option_B,
    ordre,
    points
FROM question
ORDER BY ordre;

-- 5. Voir le contenu de tentative avec JSON
SELECT 
    HEX(id) AS tentative_id,
    questions_ids,
    reponses,
    score,
    statut,
    JSON_LENGTH(questions_ids) AS nb_questions_tirees,
    JSON_LENGTH(reponses) AS nb_reponses
FROM tentative;
```

---

## ✅ CHECKLIST COMPLÈTE DE TEST

### Infrastructure
- [ ] MySQL démarré (port 3306)
- [ ] RabbitMQ démarré (port 5672, Web UI :15672)
- [ ] Keycloak démarré (port 8180)

### Keycloak Configuration
- [ ] Realm `skillforge` créé
- [ ] Rôles TEACHER et STUDENT créés
- [ ] Client `ms-evaluations` créé avec secret
- [ ] User `teacher1` créé avec rôle TEACHER
- [ ] User `student1` créé avec rôle STUDENT
- [ ] Token TEACHER obtenu
- [ ] Token STUDENT obtenu

### Tests Fonctionnels (TEACHER)
- [ ] Créer évaluation → 201 Created
- [ ] Créer 3 questions avec options JSON → 201 Created
- [ ] Consulter questions → options au format JSON ✅
- [ ] Publier évaluation → statut PUBLIEE

### Tests Fonctionnels (STUDENT)
- [ ] Consulter évaluations → 200 OK
- [ ] Essayer créer évaluation → 403 Forbidden ✅
- [ ] Générer questionnaire → 201 Created (sans bonneReponse)
- [ ] Soumettre réponses → 200 OK
- [ ] Corriger tentative → score calculé, statut VALIDEE si >= scoreMinimum

### Vérifications Base de Données
- [ ] 3 tables seulement (evaluation, question, tentative)
- [ ] Table `question` a colonne `options` JSON
- [ ] Table `question` a `bonne_reponse` VARCHAR(500)
- [ ] Table `tentative` a colonne `questions_ids` JSON
- [ ] Table `tentative` a colonne `reponses` JSON
- [ ] Pas de tables `question_options` ni `tentative_reponses`

### Vérifications RabbitMQ
- [ ] Exchange `skillforge.events` créé
- [ ] Queue `ms4.assessment.validated.demo` créée (si demo mode)
- [ ] Message publié quand tentative VALIDEE
- [ ] Listener de démo reçoit l'événement (logs MS4)

### Tests de Sécurité
- [ ] STUDENT ne peut pas créer évaluation → 403
- [ ] Questions retournées SANS bonneReponse
- [ ] Réponse pour question non tirée → 400 Bad Request
- [ ] Correction calcule UNIQUEMENT sur questions_ids

---

## 🎉 RÉSULTAT ATTENDU

Si TOUS les tests passent :

✅ **Structure simplifiée** : 3 tables (au lieu de 5)  
✅ **Options JSON** : Flexible (nombre de choix variable)  
✅ **questions_ids JSON** : Trace des questions tirées  
✅ **Validation stricte** : Impossible de tricher  
✅ **Sécurité** : RBAC fonctionne (TEACHER vs STUDENT)  
✅ **RabbitMQ** : Événement publié quand VALIDEE  
✅ **Algorithmes avancés** : generer() et corriger() fonctionnent  

---

## 🐛 Problèmes Courants

### Erreur 401 Unauthorized
→ Token expiré (durée 5 min), regénérer avec la commande PowerShell

### Erreur 403 Forbidden
→ Mauvais rôle, vérifier que le token correspond au rôle attendu

### Questions sans options JSON
→ Vérifier le Request Body dans Swagger : `"options": {"A": "texte", "B": "texte"}`

### RabbitMQ pas de message
→ Vérifier `skillforge.demo-consumer=true` dans application.properties

### MySQL tables manquantes
→ Vérifier les logs Hibernate au démarrage de MS4

---

**🎉 TEST COMPLET DE MS4 TERMINÉ !**
