# 🗄️ Simplification de la Base de Données MS4

Explication en français des changements effectués pour correspondre à la présentation du projet.

---

## 📊 Structure AVANT (Ancienne version)

### Tables existantes
1. **evaluation** ✅ (table avec CRUD)
2. **question** ✅ (table avec CRUD)
   - Colonnes: `choix_a`, `choix_b`, `choix_c`, `choix_d` (4 colonnes séparées)
   - `bonne_reponse` VARCHAR(1) : seulement "A", "B", "C" ou "D"
3. **question_options** ❌ (table technique inutile, créée par `@ElementCollection`)
4. **tentative** (table technique sans CRUD)
5. **tentative_reponses** ❌ (table technique inutile, créée par `@ElementCollection`)

**❌ Problèmes** :
- Trop de tables techniques (question_options, tentative_reponses)
- Structure rigide (toujours 4 choix A,B,C,D)
- bonne_reponse limitée à 1 caractère

---

## 📊 Structure APRÈS (Nouvelle version simplifiée)

### Tables finales
1. **evaluation** ✅ (table avec CRUD)
2. **question** ✅ (table avec CRUD)
   - **Colonne JSON `options`** : `{"A": "texte", "B": "texte", "C": "texte"}`
   - **`bonne_reponse` VARCHAR(500)** : peut être "A", "B"... OU un texte libre
3. **tentative** ✅ (table technique, PAS de CRUD)
   - **Colonne JSON `questions_ids`** : `["uuid1", "uuid2", "uuid3"]`
   - **Colonne JSON `reponses`** : `{"uuid1": "A", "uuid2": "B"}`

**✅ Avantages** :
- Seulement 3 tables (au lieu de 5)
- Structure flexible (nombre de choix variable)
- JSON natif MySQL 5.7+ (performant et indexable)

---

## 🔧 Changements Détaillés

### 1. Table `question` - Simplifiée

#### AVANT :
```sql
CREATE TABLE question (
    id BINARY(16) PRIMARY KEY,
    evaluation_id BINARY(16) NOT NULL,
    enonce VARCHAR(2000) NOT NULL,
    bonne_reponse VARCHAR(1) NOT NULL,  -- Seulement "A", "B", "C" ou "D"
    choix_a VARCHAR(500),
    choix_b VARCHAR(500),
    choix_c VARCHAR(500),
    choix_d VARCHAR(500),
    ordre INT NOT NULL,
    points DOUBLE NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    FOREIGN KEY (evaluation_id) REFERENCES evaluation(id)
);

-- Table technique inutile (créée par @ElementCollection)
CREATE TABLE question_options (
    question_id BINARY(16),
    option_text VARCHAR(500),
    options_ORDER INT,
    PRIMARY KEY (question_id, options_ORDER)
);
```

#### APRÈS :
```sql
CREATE TABLE question (
    id BINARY(16) PRIMARY KEY,
    evaluation_id BINARY(16) NOT NULL,
    enonce VARCHAR(2000) NOT NULL,
    bonne_reponse VARCHAR(500) NOT NULL,  -- ✅ Peut être "A" OU un texte libre
    options JSON,  -- ✅ {"A": "texte", "B": "texte", ...}
    ordre INT NOT NULL,
    points DOUBLE NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    FOREIGN KEY (evaluation_id) REFERENCES evaluation(id)
);

-- ✅ Plus de table question_options !
```

**Changements** :
- ✅ `options` : colonne JSON (au lieu de 4 colonnes + table séparée)
- ✅ `bonne_reponse` : VARCHAR(500) (au lieu de VARCHAR(1))
- ❌ Supprimé : `choix_a`, `choix_b`, `choix_c`, `choix_d`
- ❌ Supprimé : table `question_options`

---

### 2. Table `tentative` - Simplifiée

#### AVANT :
```sql
CREATE TABLE tentative (
    id BINARY(16) PRIMARY KEY,
    evaluation_id BINARY(16) NOT NULL,
    user_id BINARY(16) NOT NULL,
    score DOUBLE NOT NULL DEFAULT 0.0,
    statut VARCHAR(20) NOT NULL,
    date_debut DATETIME NOT NULL,
    date_fin DATETIME
);

-- Table technique inutile (créée par @ElementCollection)
CREATE TABLE tentative_reponses (
    tentative_id BINARY(16),
    question_id VARCHAR(255),
    reponse VARCHAR(500),
    PRIMARY KEY (tentative_id, question_id)
);
```

#### APRÈS :
```sql
CREATE TABLE tentative (
    id BINARY(16) PRIMARY KEY,
    evaluation_id BINARY(16) NOT NULL,
    user_id BINARY(16) NOT NULL,
    questions_ids JSON,  -- ✅ ["uuid1", "uuid2", "uuid3"]
    reponses JSON,       -- ✅ {"uuid1": "A", "uuid2": "B"}
    score DOUBLE NOT NULL DEFAULT 0.0,
    statut VARCHAR(20) NOT NULL,
    date_debut DATETIME NOT NULL,
    date_fin DATETIME
);

-- ✅ Plus de table tentative_reponses !
```

**Changements** :
- ✅ `questions_ids` JSON : liste ordonnée des questions tirées par `genererQuestionnaire()`
- ✅ `reponses` JSON : map `{questionId: reponse}`
- ❌ Supprimé : table `tentative_reponses`

---

## 🚀 Impact sur les Endpoints

### Endpoints avec CRUD (inchangés)
- ✅ `POST /api/v1/evaluations` - Créer évaluation
- ✅ `GET /api/v1/evaluations` - Lister évaluations
- ✅ `PATCH /api/v1/evaluations/{id}` - Modifier évaluation
- ✅ `DELETE /api/v1/evaluations/{id}` - Supprimer évaluation
- ✅ `POST /api/v1/questions` - Créer question
- ✅ `GET /api/v1/questions` - Lister questions
- ✅ `PATCH /api/v1/questions/{id}` - Modifier question
- ✅ `DELETE /api/v1/questions/{id}` - Supprimer question

### Endpoints techniques (tentative, PAS de CRUD)
- ✅ `POST /api/v1/evaluations/{id}/generer` - Génère une tentative + remplit `questions_ids`
- ✅ `POST /api/v1/tentatives/{id}/soumettre` - Remplit `reponses` JSON
- ✅ `POST /api/v1/tentatives/{id}/corriger` - Calcule score sur `questions_ids` uniquement
- ❌ **PAS** de `POST /api/v1/tentatives` (création manuelle interdite)
- ❌ **PAS** de `GET /api/v1/tentatives` (liste complète interdite)
- ❌ **PAS** de `DELETE /api/v1/tentatives` (suppression interdite)

---

## 🧪 SQL pour Vérifier dans phpMyAdmin

### 1. Vérifier la structure des tables

```sql
-- Connexion à la base
USE evaluations_db;

-- Lister toutes les tables
SHOW TABLES;
-- Résultat attendu : evaluation, question, tentative (3 tables seulement)

-- Voir la structure de la table question
DESCRIBE question;
-- Vérifier : colonne "options" de type JSON
-- Vérifier : colonne "bonne_reponse" VARCHAR(500)

-- Voir la structure de la table tentative
DESCRIBE tentative;
-- Vérifier : colonne "questions_ids" de type JSON
-- Vérifier : colonne "reponses" de type JSON
```

### 2. Insérer une évaluation de test

```sql
-- Créer une évaluation
INSERT INTO evaluation (id, titre, description, formation_ref, statut, duree_minutes, score_minimum, created_at, updated_at)
VALUES (
    UNHEX(REPLACE(UUID(), '-', '')),
    'Test Java Basics',
    'Évaluation simplifiée',
    UNHEX(REPLACE('123e4567-e89b-12d3-a456-426614174000', '-', '')),
    'PUBLIEE',
    60,
    70.0,
    NOW(),
    NOW()
);

-- Récupérer l'ID de l'évaluation créée
SET @evaluation_id = (SELECT id FROM evaluation WHERE titre = 'Test Java Basics' LIMIT 1);
SELECT HEX(@evaluation_id) AS evaluation_id_hex;
```

### 3. Insérer des questions avec JSON

```sql
-- Question 1 avec options JSON
INSERT INTO question (id, evaluation_id, enonce, bonne_reponse, options, ordre, points, created_at, updated_at)
VALUES (
    UNHEX(REPLACE(UUID(), '-', '')),
    @evaluation_id,
    'Qu\'est-ce que Java ?',
    'A',  -- La bonne réponse est "A"
    JSON_OBJECT(
        'A', 'Un langage de programmation',
        'B', 'Un café',
        'C', 'Un framework',
        'D', 'Une base de données'
    ),
    1,
    10.0,
    NOW(),
    NOW()
);

-- Question 2
INSERT INTO question (id, evaluation_id, enonce, bonne_reponse, options, ordre, points, created_at, updated_at)
VALUES (
    UNHEX(REPLACE(UUID(), '-', '')),
    @evaluation_id,
    'JVM signifie ?',
    'B',
    JSON_OBJECT(
        'A', 'Java Validation Machine',
        'B', 'Java Virtual Machine',
        'C', 'Java Version Manager',
        'D', 'Java Variable Memory'
    ),
    2,
    10.0,
    NOW(),
    NOW()
);
```

### 4. Vérifier les données JSON

```sql
-- Voir les questions avec leurs options JSON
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
WHERE evaluation_id = @evaluation_id
ORDER BY ordre;
```

### 5. Simuler une tentative avec questions_ids et reponses JSON

```sql
-- Récupérer les IDs des questions
SET @question1_id = (SELECT HEX(id) FROM question WHERE evaluation_id = @evaluation_id AND ordre = 1);
SET @question2_id = (SELECT HEX(id) FROM question WHERE evaluation_id = @evaluation_id AND ordre = 2);

-- Créer une tentative avec questions_ids JSON
INSERT INTO tentative (id, evaluation_id, user_id, questions_ids, reponses, score, statut, date_debut)
VALUES (
    UNHEX(REPLACE(UUID(), '-', '')),
    @evaluation_id,
    UNHEX(REPLACE('550e8400-e29b-41d4-a716-446655440000', '-', '')),  -- UUID étudiant fictif
    JSON_ARRAY(@question1_id, @question2_id),  -- Liste des questions tirées
    JSON_OBJECT(@question1_id, 'A', @question2_id, 'B'),  -- Réponses de l'étudiant
    0.0,
    'EN_COURS',
    NOW()
);
```

### 6. Vérifier la tentative créée

```sql
-- Voir les tentatives avec leurs JSON
SELECT 
    HEX(id) AS tentative_id,
    HEX(evaluation_id) AS evaluation_id,
    HEX(user_id) AS user_id,
    questions_ids,
    reponses,
    score,
    statut,
    date_debut
FROM tentative;

-- Extraire des valeurs spécifiques du JSON
SELECT 
    HEX(id) AS tentative_id,
    JSON_LENGTH(questions_ids) AS nombre_questions,
    JSON_LENGTH(reponses) AS nombre_reponses,
    JSON_EXTRACT(reponses, CONCAT('$."', @question1_id, '"')) AS reponse_question1
FROM tentative;
```

### 7. Nettoyer les données de test

```sql
-- Supprimer les données de test
DELETE FROM tentative WHERE evaluation_id = @evaluation_id;
DELETE FROM question WHERE evaluation_id = @evaluation_id;
DELETE FROM evaluation WHERE id = @evaluation_id;
```

---

## 🔍 Vérifications Importantes

### 1. Vérifier qu'il n'y a QUE 3 tables

```sql
SHOW TABLES;
```

**Résultat attendu** :
```
+---------------------------+
| Tables_in_evaluations_db  |
+---------------------------+
| evaluation                |
| question                  |
| tentative                 |
+---------------------------+
```

**❌ Si tu vois** :
- `question_options` → À SUPPRIMER (table inutile de l'ancienne version)
- `tentative_reponses` → À SUPPRIMER

**Commandes pour nettoyer** :
```sql
DROP TABLE IF EXISTS question_options;
DROP TABLE IF EXISTS tentative_reponses;
```

### 2. Vérifier le type JSON

```sql
SHOW COLUMNS FROM question LIKE 'options';
SHOW COLUMNS FROM tentative LIKE 'questions_ids';
SHOW COLUMNS FROM tentative LIKE 'reponses';
```

**Résultat attendu** : Type = `json`

---

## 📝 Résumé des Changements

| Élément | AVANT | APRÈS | Raison |
|---------|-------|-------|--------|
| **Tables totales** | 5 | 3 | Suppression tables techniques |
| **question.choix_a/b/c/d** | 4 colonnes | ❌ Supprimé | Remplacé par JSON `options` |
| **question.options** | ❌ | ✅ Colonne JSON | Flexible (2, 3, 4+ choix) |
| **question.bonne_reponse** | VARCHAR(1) | VARCHAR(500) | Support texte libre |
| **question_options** | Table séparée | ❌ Supprimé | Inutile avec JSON |
| **tentative.reponses** | Table séparée | ✅ Colonne JSON | Simplifie la structure |
| **tentative.questions_ids** | ❌ | ✅ Colonne JSON | Trace les questions tirées |
| **tentative_reponses** | Table séparée | ❌ Supprimé | Inutile avec JSON |

---

## ✅ Avantages de la Simplification

1. **Moins de tables** : 3 au lieu de 5 (maintenance plus facile)
2. **Flexibilité** : Nombre de choix variable (2, 3, 4, 5...)
3. **Performance** : JSON natif MySQL (indexation possible, requêtes rapides)
4. **Conformité** : Correspond exactement à la présentation du projet
5. **Clart é** : Seules les tables avec CRUD sont "vraies" tables (Evaluation, Question)

---

## 🎓 Explication pour l'Équipe

**Pourquoi JSON au lieu de colonnes séparées ?**
- Plus flexible : on peut avoir 2, 3, 4 ou plus de choix
- MySQL 5.7+ supporte JSON natif avec indexation
- Moins de tables techniques (pas besoin de `@ElementCollection`)

**Pourquoi `questions_ids` dans tentative ?**
- On doit savoir quelles questions ont été tirées par `genererQuestionnaire()`
- La correction (`corriger()`) ne doit scorer QUE ces questions-là
- Évite les fraudes (répondre à des questions non tirées)

**Pourquoi tentative n'a PAS de CRUD ?**
- Tentative est une table TECHNIQUE (gérée par l'algo, pas par l'utilisateur)
- Créée automatiquement par `POST /evaluations/{id}/generer`
- Mise à jour automatiquement par `POST /tentatives/{id}/corriger`
- L'étudiant ne peut pas créer/supprimer manuellement une tentative

---

**🎉 Base de données simplifiée et conforme à la présentation !**
