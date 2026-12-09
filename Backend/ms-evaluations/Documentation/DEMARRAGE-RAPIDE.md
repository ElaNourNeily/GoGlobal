# ⚡ Démarrage Rapide MS4-Évaluations

Guide ultra-rapide pour tester MS4 en 10 minutes.

---

## 📋 Pré-requis

✅ Docker Desktop démarré  
✅ IntelliJ IDEA ouvert sur le projet  
✅ Java 17+ installé

---

## 🚀 Étapes Rapides

### 1️⃣ Démarrer l'infrastructure (2 min)

```powershell
cd "c:\Users\ce pc\Desktop\tavaille\ms-evaluations\Documentation"
.\start-infrastructure.ps1
```

**Attendre** que tout soit UP (MySQL, RabbitMQ, Keycloak).

---

### 2️⃣ Configurer Keycloak (3 min - première fois seulement)

1. Ouvrir http://localhost:8180 (admin / admin)
2. Créer realm `skillforge`
3. Créer rôles : `TEACHER`, `STUDENT`
4. Créer client `ms-evaluations` avec **Client authentication = ON**
5. Copier le **Client Secret** (onglet Credentials)
6. Créer utilisateurs :
   - `teacher1` / `teacher123` → rôle TEACHER
   - `student1` / `student123` → rôle STUDENT

---

### 3️⃣ Démarrer MS4 (1 min)

Dans IntelliJ :
- **Run** → `EvaluationsApplication`
- Attendre les logs : `Started EvaluationsApplication in X seconds`

---

### 4️⃣ Ouvrir Swagger UI

**URL** : http://localhost:8084/swagger-ui.html

---

### 5️⃣ Obtenir Token TEACHER (1 min)

**PowerShell** (remplace `YOUR_CLIENT_SECRET`) :

```powershell
$response = Invoke-RestMethod -Method POST -Uri "http://localhost:8180/realms/skillforge/protocol/openid-connect/token" -Body @{
    client_id = "ms-evaluations"
    client_secret = "YOUR_CLIENT_SECRET"
    grant_type = "password"
    username = "teacher1"
    password = "teacher123"
} -ContentType "application/x-www-form-urlencoded"

$response.access_token
```

**Copier le token** et dans Swagger :
- Cliquer **Authorize**
- Coller `Bearer YOUR_TOKEN_HERE`
- **Authorize** → **Close**

---

### 6️⃣ Tester les 3 opérations principales (3 min)

#### A) Créer une Évaluation

**POST /api/v1/evaluations** :

```json
{
  "titre": "Test Java",
  "description": "Test rapide",
  "formationRef": "12345678-1234-1234-1234-123456789012",
  "statut": "BROUILLON",
  "dureeMinutes": 30,
  "scoreMinimum": 60.0
}
```

**📋 COPIER l'ID** de l'évaluation retourné.

---

#### B) Créer une Question

**POST /api/v1/questions** (remplace `EVALUATION_ID`) :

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

---

#### C) Publier l'Évaluation

**PATCH /api/v1/evaluations/{id}** :

```json
{
  "statut": "PUBLIEE"
}
```

---

#### D) Obtenir Token STUDENT et Générer Questionnaire

**PowerShell** :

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

Dans Swagger : **Authorize** → Remplacer le token

**POST /api/v1/evaluations/{id}/generer** :

```json
{
  "nombreQuestions": 1
}
```

**📋 COPIER l'ID** de la tentative retournée.

---

#### E) Soumettre Réponses

**POST /api/v1/tentatives/{id}/soumettre** (remplace `TENTATIVE_ID` et `QUESTION_ID`) :

```json
{
  "QUESTION_ID": "A"
}
```

---

#### F) Corriger la Tentative

**POST /api/v1/tentatives/{id}/corriger**

**Résultat** : Score calculé automatiquement (10.0 si bonne réponse, 0.0 sinon)

---

## ✅ Vérifications Rapides

### Vérifier la Base de Données (MySQL)

**phpMyAdmin** : http://localhost:8081 (root / rootpassword)

**Requêtes SQL** :

```sql
USE evaluations_db;

-- Vérifier 3 tables seulement (pas question_options ni tentative_reponses)
SHOW TABLES;

-- Vérifier options JSON dans question
SELECT id, enonce, options, bonne_reponse 
FROM question;

-- Vérifier questions_ids et reponses JSON dans tentative
SELECT id, evaluation_id, user_id, questions_ids, reponses, score, statut 
FROM tentative;
```

**✅ Attendu** :
- Table `question` : colonne `options` contient `{"A": "...", "B": "..."}`
- Table `tentative` : colonnes `questions_ids` et `reponses` sont JSON
- **PAS** de tables `question_options` ni `tentative_reponses`

---

### Vérifier RabbitMQ

**RabbitMQ Management** : http://localhost:15672 (guest / guest)

1. **Queues** → Chercher `assessments.validated.queue`
2. Après `corriger()` avec statut `VALIDEE`, vérifier 1 message dans la queue

---

## 📚 Documentation Complète

Pour tous les détails et les tests avancés, consulter :

- **TEST-SWAGGER-COMPLET.md** - Guide de test complet avec tous les endpoints
- **TEST-COMPLET-MS4.md** - Tests avec SQL et RabbitMQ
- **00-LIRE-EN-PREMIER.md** - Vue d'ensemble des changements
- **DATABASE-SIMPLIFICATION.md** - Explication de la simplification
- **MIGRATION-SQL.md** - Scripts de migration

---

## 🆘 Problèmes Courants

### MS4 ne démarre pas

```powershell
# Vérifier que MySQL est UP
docker ps | Select-String "mysql"

# Vérifier les logs
# Dans IntelliJ : Run window → onglet Console
```

### "Unauthorized" dans Swagger

- Token expiré (durée de vie : 5 min par défaut)
- Redemander un token avec le script PowerShell
- Vérifier que tu as cliqué **Authorize** dans Swagger

### "Forbidden" (STUDENT ne peut pas créer)

- ✅ **C'est normal** : STUDENT peut seulement LIRE
- Utiliser le token TEACHER pour créer/modifier

### "400 Bad Request: Question not in attempt"

- ✅ **C'est normal** : `corriger()` vérifie que les réponses correspondent aux questions tirées
- Vérifier que l'ID de question dans `soumettre()` est bien dans `questions_ids` de la tentative

---

## 🎯 Checklist Test Rapide

- [ ] Infrastructure démarrée (MySQL, RabbitMQ, Keycloak)
- [ ] Keycloak configuré (realm, rôles, client, users)
- [ ] MS4 démarré (port 8084)
- [ ] Token TEACHER obtenu
- [ ] Évaluation créée (statut BROUILLON)
- [ ] 3 questions créées avec options JSON
- [ ] Évaluation publiée (statut PUBLIEE)
- [ ] Token STUDENT obtenu
- [ ] Questionnaire généré (tentative créée)
- [ ] Réponses soumises
- [ ] Tentative corrigée (score calculé)
- [ ] MySQL vérifié (3 tables, JSON OK)
- [ ] RabbitMQ vérifié (1 message dans queue)

---

## 🚀 Prêt ?

**Commence par** :
1. Lancer `start-infrastructure.ps1`
2. Configurer Keycloak (une seule fois)
3. Démarrer MS4 dans IntelliJ
4. Ouvrir http://localhost:8084/swagger-ui.html
5. Suivre ce guide pas à pas

**Bon test !** 🎉
