# 🔍 Vérification Base de Données MS4

Guide visuel pour vérifier que la simplification de la BDD est correcte.

---

## ✅ Objectif

Vérifier que MS4 utilise bien **3 tables seulement** avec colonnes JSON (pas de tables intermédiaires).

---

## 🗄️ Structure Attendue

### ✅ Tables Existantes (3 seulement)

```
evaluations_db
├── evaluation (table avec CRUD)
├── question (table avec CRUD)
└── tentative (table TECHNIQUE, sans CRUD)
```

### ❌ Tables NON Existantes (supprimées)

```
❌ question_options (supprimée - remplacée par colonne JSON)
❌ tentative_reponses (supprimée - remplacée par colonne JSON)
❌ tentative_questions (n'a jamais existé)
```

---

## 📊 Vérification Étape par Étape

### 1️⃣ Accéder à phpMyAdmin

**URL** : http://localhost:8081  
**Login** : `root`  
**Password** : `rootpassword`

**Base de données** : `evaluations_db`

---

### 2️⃣ Lister les Tables

**SQL** :

```sql
USE evaluations_db;
SHOW TABLES;
```

**Résultat Attendu** :

```
+---------------------------+
| Tables_in_evaluations_db  |
+---------------------------+
| evaluation                |
| question                  |
| tentative                 |
+---------------------------+
3 rows in set
```

**✅ Vérifier** : EXACTEMENT 3 tables, pas plus.

---

### 3️⃣ Vérifier Structure de `evaluation`

**SQL** :

```sql
DESCRIBE evaluation;
```

**Colonnes Attendues** :

| Field           | Type         | Null | Key | Default | Extra          |
|-----------------|--------------|------|-----|---------|----------------|
| id              | binary(16)   | NO   | PRI | NULL    |                |
| titre           | varchar(255) | NO   |     | NULL    |                |
| description     | text         | YES  |     | NULL    |                |
| formation_ref   | binary(16)   | NO   |     | NULL    |                |
| statut          | varchar(20)  | NO   |     | NULL    |                |
| duree_minutes   | int          | YES  |     | NULL    |                |
| score_minimum   | double       | YES  |     | NULL    |                |
| created_at      | datetime(6)  | NO   |     | NULL    |                |
| updated_at      | datetime(6)  | NO   |     | NULL    |                |

**✅ OK** : Structure standard, pas de colonne JSON ici.

---

### 4️⃣ Vérifier Structure de `question` (IMPORTANT)

**SQL** :

```sql
DESCRIBE question;
```

**Colonnes Attendues** :

| Field          | Type         | Null | Key | Default | Extra |
|----------------|--------------|------|-----|---------|-------|
| id             | binary(16)   | NO   | PRI | NULL    |       |
| evaluation_id  | binary(16)   | NO   | MUL | NULL    |       |
| enonce         | varchar(2000)| NO   |     | NULL    |       |
| **bonne_reponse** | **varchar(500)** | NO | | NULL | ✅ VARCHAR(500) |
| **options**    | **json**     | YES  |     | NULL    | ✅ JSON |
| ordre          | int          | NO   |     | NULL    |       |
| points         | double       | NO   |     | NULL    |       |
| created_at     | datetime(6)  | NO   |     | NULL    |       |
| updated_at     | datetime(6)  | NO   |     | NULL    |       |

**✅ Vérifier** :
- Colonne `bonne_reponse` : **VARCHAR(500)** (pas VARCHAR(1))
- Colonne `options` : **JSON** (pas TEXT)
- **PAS** de colonnes `choix_a`, `choix_b`, `choix_c`, `choix_d`
- **PAS** de colonne `type_question`

---

### 5️⃣ Vérifier Contenu de `question.options`

**SQL** :

```sql
SELECT 
    id,
    enonce,
    options,
    bonne_reponse,
    points
FROM question
LIMIT 3;
```

**Résultat Attendu** :

| id (UUID) | enonce | options | bonne_reponse | points |
|-----------|--------|---------|---------------|--------|
| abc...123 | Qu'est-ce que Java ? | `{"A": "Un langage de programmation", "B": "Un café", "C": "Un framework"}` | A | 10.0 |
| def...456 | JVM signifie ? | `{"A": "Java Validation Machine", "B": "Java Virtual Machine", "C": "Java Version Manager"}` | B | 10.0 |

**✅ Vérifier** :
- `options` est un **objet JSON** : `{"A": "...", "B": "..."}`
- **PAS** un array : `["...", "..."]`
- **PAS** du texte brut : `"A,B,C"`
- `bonne_reponse` peut être "A", "B", "C" ou un texte libre

---

### 6️⃣ Vérifier Structure de `tentative` (IMPORTANT)

**SQL** :

```sql
DESCRIBE tentative;
```

**Colonnes Attendues** :

| Field           | Type        | Null | Key | Default | Extra |
|-----------------|-------------|------|-----|---------|-------|
| id              | binary(16)  | NO   | PRI | NULL    |       |
| evaluation_id   | binary(16)  | NO   |     | NULL    |       |
| user_id         | binary(16)  | NO   |     | NULL    |       |
| **questions_ids** | **json**  | YES  |     | NULL    | ✅ JSON |
| **reponses**    | **json**    | YES  |     | NULL    | ✅ JSON |
| score           | double      | NO   |     | NULL    |       |
| statut          | varchar(20) | NO   |     | NULL    |       |
| date_debut      | datetime(6) | NO   |     | NULL    |       |
| date_fin        | datetime(6) | YES  |     | NULL    |       |

**✅ Vérifier** :
- Colonne `questions_ids` : **JSON** (liste des UUIDs des questions tirées)
- Colonne `reponses` : **JSON** (map questionId → réponse)
- **PAS** de colonne `questions` (relation @ManyToMany)

---

### 7️⃣ Vérifier Contenu de `tentative` (après genererQuestionnaire)

**SQL** :

```sql
SELECT 
    id,
    evaluation_id,
    user_id,
    questions_ids,
    reponses,
    score,
    statut
FROM tentative
LIMIT 3;
```

**Résultat Attendu** :

| id (UUID) | evaluation_id | user_id | questions_ids | reponses | score | statut |
|-----------|---------------|---------|---------------|----------|-------|--------|
| xyz...789 | abc...123     | user... | `["q1-uuid", "q2-uuid", "q3-uuid"]` | `{"q1-uuid": "A", "q2-uuid": "B"}` | 20.0 | VALIDEE |

**✅ Vérifier** :
- `questions_ids` est un **array JSON** : `["uuid1", "uuid2", "uuid3"]`
- `reponses` est un **objet JSON** : `{"uuid1": "A", "uuid2": "B"}`
- **PAS** de table séparée `tentative_reponses`

---

### 8️⃣ Vérifier Qu'il N'Y A PAS de Tables Intermédiaires

**SQL** :

```sql
SHOW TABLES LIKE '%options%';
SHOW TABLES LIKE '%reponses%';
SHOW TABLES LIKE '%questions%';
```

**Résultat Attendu** :

```
Empty set (0.00 sec)
```

**✅ Aucune** table avec ces noms ne doit exister.

---

## 🧪 Tests de Validation

### Test 1 : Insertion Question avec Options JSON

**SQL** :

```sql
INSERT INTO question (
    id, 
    evaluation_id, 
    enonce, 
    bonne_reponse, 
    options, 
    ordre, 
    points, 
    created_at, 
    updated_at
) VALUES (
    UNHEX(REPLACE(UUID(), '-', '')),
    (SELECT id FROM evaluation LIMIT 1),
    'Test question',
    'A',
    '{"A": "Option A", "B": "Option B", "C": "Option C"}',
    99,
    5.0,
    NOW(),
    NOW()
);
```

**✅ Doit fonctionner** sans erreur.

---

### Test 2 : Lecture Options JSON

**SQL** :

```sql
SELECT 
    enonce,
    JSON_EXTRACT(options, '$.A') AS option_a,
    JSON_EXTRACT(options, '$.B') AS option_b,
    bonne_reponse
FROM question
WHERE ordre = 99;
```

**Résultat Attendu** :

| enonce        | option_a    | option_b    | bonne_reponse |
|---------------|-------------|-------------|---------------|
| Test question | "Option A"  | "Option B"  | A             |

**✅ Extraction JSON** doit fonctionner.

---

### Test 3 : Insertion Tentative avec JSON

**SQL** :

```sql
INSERT INTO tentative (
    id,
    evaluation_id,
    user_id,
    questions_ids,
    reponses,
    score,
    statut,
    date_debut
) VALUES (
    UNHEX(REPLACE(UUID(), '-', '')),
    (SELECT id FROM evaluation LIMIT 1),
    UNHEX(REPLACE('12345678-1234-1234-1234-123456789012', '-', '')),
    '["q1-uuid", "q2-uuid", "q3-uuid"]',
    '{"q1-uuid": "A", "q2-uuid": "B"}',
    15.0,
    'VALIDEE',
    NOW()
);
```

**✅ Doit fonctionner** sans erreur.

---

### Test 4 : Lecture questions_ids JSON

**SQL** :

```sql
SELECT 
    id,
    JSON_LENGTH(questions_ids) AS nombre_questions,
    JSON_EXTRACT(questions_ids, '$[0]') AS premiere_question,
    JSON_LENGTH(reponses) AS nombre_reponses
FROM tentative
WHERE statut = 'VALIDEE'
LIMIT 1;
```

**Résultat Attendu** :

| id (UUID) | nombre_questions | premiere_question | nombre_reponses |
|-----------|------------------|-------------------|-----------------|
| xyz...    | 3                | "q1-uuid"         | 2               |

**✅ Fonctions JSON** doivent fonctionner.

---

## 🎯 Checklist Finale

- [ ] **3 tables exactement** : `evaluation`, `question`, `tentative`
- [ ] **PAS** de table `question_options`
- [ ] **PAS** de table `tentative_reponses`
- [ ] **PAS** de table `tentative_questions`
- [ ] Table `question` : colonne `options` de type **JSON**
- [ ] Table `question` : colonne `bonne_reponse` de type **VARCHAR(500)**
- [ ] Table `tentative` : colonne `questions_ids` de type **JSON**
- [ ] Table `tentative` : colonne `reponses` de type **JSON**
- [ ] `question.options` contient un **objet JSON** (pas array)
- [ ] `tentative.questions_ids` contient un **array JSON** (pas string)
- [ ] `tentative.reponses` contient un **objet JSON** (pas string)
- [ ] Les 4 tests SQL d'insertion/lecture fonctionnent

---

## ✅ Si Tout est OK

**Félicitations !** La base de données est correctement simplifiée selon la présentation. 🎉

**Prochaines étapes** :
1. Tester les endpoints avec Swagger UI (voir `TEST-SWAGGER-COMPLET.md`)
2. Vérifier que `corriger()` valide strictement les `questions_ids`
3. Vérifier RabbitMQ (message publié après `corriger()`)

---

## ❌ Si Quelque Chose Cloche

### Problème : Tables `question_options` ou `tentative_reponses` existent encore

**Solution** : Supprimer la base et recréer

```sql
DROP DATABASE evaluations_db;
CREATE DATABASE evaluations_db;
```

Puis redémarrer MS4 (Hibernate va recréer les tables).

---

### Problème : Colonne `options` est de type TEXT (pas JSON)

**Solution** : Vérifier `Question.java`

```java
@JdbcTypeCode(SqlTypes.JSON)
@Column(name = "options", columnDefinition = "JSON")
private Map<String, String> options = new LinkedHashMap<>();
```

**Vérifier `application.properties`** :

```properties
spring.jpa.hibernate.ddl-auto=create
# (pour recréer les tables au démarrage)
```

Puis **redémarrer MS4**.

---

### Problème : `bonne_reponse` est VARCHAR(1) (pas 500)

**Solution** : Vérifier `Question.java`

```java
@Column(name = "bonne_reponse", nullable = false, length = 500)
private String bonneReponse;
```

Puis **redémarrer MS4** avec `ddl-auto=create` pour recréer.

---

## 📚 Documentation Associée

- **DATABASE-SIMPLIFICATION.md** - Explication complète de la simplification
- **MIGRATION-SQL.md** - Scripts de migration depuis ancienne structure
- **CLASS-DIAGRAM-SIMPLIFIED.md** - Diagramme de classes
- **CHANGES-SUMMARY-FR.md** - Comparaison avant/après

---

## 🆘 Aide

Si la vérification échoue :
1. Consulter les logs de MS4 au démarrage (onglet Console IntelliJ)
2. Vérifier les scripts SQL `CREATE TABLE` générés par Hibernate
3. Consulter `TROUBLESHOOTING.md` pour les erreurs communes

**Bon courage !** 💪
