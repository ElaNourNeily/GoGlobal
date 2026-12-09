# 🔄 Migration SQL - Ancienne → Nouvelle Structure

Script SQL pour migrer de l'ancienne structure vers la nouvelle structure simplifiée.

---

## ⚠️ ATTENTION

**Ce script supprime les données existantes !**  
À utiliser UNIQUEMENT sur une base de développement.

En production, il faudrait migrer les données (pas les supprimer).

---

## 📋 Étape 1 : Sauvegarder les Données Existantes (Optionnel)

```sql
-- Se connecter à MySQL
USE evaluations_db;

-- Exporter les données avant migration (via phpMyAdmin ou mysqldump)
-- Ou créer des tables de sauvegarde :

CREATE TABLE IF NOT EXISTS backup_evaluation AS SELECT * FROM evaluation;
CREATE TABLE IF NOT EXISTS backup_question AS SELECT * FROM question;
CREATE TABLE IF NOT EXISTS backup_tentative AS SELECT * FROM tentative;
```

---

## 📋 Étape 2 : Vérifier la Structure Actuelle

```sql
-- Lister toutes les tables
SHOW TABLES;

-- Si tu vois ces tables, elles doivent être supprimées :
-- - question_options (table technique de l'ancienne version)
-- - tentative_reponses (table technique de l'ancienne version)
```

---

## 📋 Étape 3 : Supprimer les Anciennes Tables Techniques

```sql
-- Supprimer les tables techniques de l'ancienne version
DROP TABLE IF EXISTS tentative_reponses;
DROP TABLE IF EXISTS question_options;

-- Vérifier qu'elles sont bien supprimées
SHOW TABLES;
-- Résultat attendu : evaluation, question, tentative (3 tables seulement)
```

---

## 📋 Étape 4 : Modifier la Structure de `question`

```sql
-- Supprimer les anciennes colonnes choix_a/b/c/d
ALTER TABLE question 
DROP COLUMN IF EXISTS choix_a,
DROP COLUMN IF EXISTS choix_b,
DROP COLUMN IF EXISTS choix_c,
DROP COLUMN IF EXISTS choix_d;

-- Modifier bonne_reponse : VARCHAR(1) → VARCHAR(500)
ALTER TABLE question 
MODIFY COLUMN bonne_reponse VARCHAR(500) NOT NULL;

-- Ajouter la colonne JSON options
ALTER TABLE question 
ADD COLUMN IF NOT EXISTS options JSON AFTER bonne_reponse;

-- Vérifier la nouvelle structure
DESCRIBE question;
```

**Résultat attendu** :
```
| Field         | Type          | Null | Key | Default | Extra |
|---------------|---------------|------|-----|---------|-------|
| id            | binary(16)    | NO   | PRI | NULL    |       |
| evaluation_id | binary(16)    | NO   | MUL | NULL    |       |
| enonce        | varchar(2000) | NO   |     | NULL    |       |
| bonne_reponse | varchar(500)  | NO   |     | NULL    |       |
| options       | json          | YES  |     | NULL    |       |
| ordre         | int           | NO   |     | NULL    |       |
| points        | double        | NO   |     | NULL    |       |
| created_at    | datetime      | NO   |     | NULL    |       |
| updated_at    | datetime      | NO   |     | NULL    |       |
```

---

## 📋 Étape 5 : Modifier la Structure de `tentative`

```sql
-- Ajouter la colonne JSON questions_ids
ALTER TABLE tentative 
ADD COLUMN IF NOT EXISTS questions_ids JSON AFTER user_id;

-- Modifier la colonne reponses (si elle existe en tant que VARCHAR, la remplacer par JSON)
ALTER TABLE tentative 
MODIFY COLUMN reponses JSON;

-- Vérifier la nouvelle structure
DESCRIBE tentative;
```

**Résultat attendu** :
```
| Field         | Type        | Null | Key | Default | Extra |
|---------------|-------------|------|-----|---------|-------|
| id            | binary(16)  | NO   | PRI | NULL    |       |
| evaluation_id | binary(16)  | NO   |     | NULL    |       |
| user_id       | binary(16)  | NO   |     | NULL    |       |
| questions_ids | json        | YES  |     | NULL    |       |
| reponses      | json        | YES  |     | NULL    |       |
| score         | double      | NO   |     | 0       |       |
| statut        | varchar(20) | NO   |     | NULL    |       |
| date_debut    | datetime    | NO   |     | NULL    |       |
| date_fin      | datetime    | YES  |     | NULL    |       |
```

---

## 📋 Étape 6 : Nettoyer les Données Incohérentes

```sql
-- Supprimer les tentatives sans questions_ids (anciennes tentatives)
DELETE FROM tentative WHERE questions_ids IS NULL;

-- Supprimer les questions sans colonne options (anciennes questions)
DELETE FROM question WHERE options IS NULL;
```

---

## 📋 Étape 7 : Vérifier la Migration

```sql
-- Compter les tables
SELECT COUNT(*) AS nombre_tables 
FROM information_schema.tables 
WHERE table_schema = 'evaluations_db';
-- Résultat attendu : 3

-- Lister les tables
SHOW TABLES;
-- Résultat attendu : evaluation, question, tentative

-- Vérifier que les colonnes JSON existent
SELECT 
    table_name,
    column_name,
    data_type
FROM information_schema.columns
WHERE table_schema = 'evaluations_db'
    AND data_type = 'json';
-- Résultat attendu : 
-- question | options | json
-- tentative | questions_ids | json
-- tentative | reponses | json
```

---

## 📋 Étape 8 : Réinitialiser Complètement (Option Alternative)

**Si tu préfères repartir de zéro avec une base propre :**

```sql
-- ⚠️ ATTENTION : Supprime TOUTES les données !

DROP DATABASE IF EXISTS evaluations_db;
CREATE DATABASE evaluations_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE evaluations_db;

-- Hibernate recréera automatiquement les tables au démarrage de MS4
-- avec la nouvelle structure (3 tables + colonnes JSON)
```

Puis redémarrer MS4 : Hibernate créera automatiquement :
- `evaluation`
- `question` (avec colonne `options` JSON)
- `tentative` (avec colonnes `questions_ids` et `reponses` JSON)

---

## 📋 Étape 9 : Tester la Nouvelle Structure

```sql
-- Test 1 : Créer une évaluation
INSERT INTO evaluation (id, titre, description, formation_ref, statut, duree_minutes, score_minimum, created_at, updated_at)
VALUES (
    UNHEX(REPLACE(UUID(), '-', '')),
    'Test Migration',
    'Test après migration',
    UNHEX(REPLACE('12345678-1234-1234-1234-123456789012', '-', '')),
    'BROUILLON',
    30,
    50.0,
    NOW(),
    NOW()
);

SET @test_eval_id = (SELECT id FROM evaluation WHERE titre = 'Test Migration');

-- Test 2 : Créer une question avec options JSON
INSERT INTO question (id, evaluation_id, enonce, bonne_reponse, options, ordre, points, created_at, updated_at)
VALUES (
    UNHEX(REPLACE(UUID(), '-', '')),
    @test_eval_id,
    'Test question migration',
    'B',
    JSON_OBJECT('A', 'Option A', 'B', 'Option B', 'C', 'Option C'),
    1,
    1.0,
    NOW(),
    NOW()
);

-- Test 3 : Vérifier que le JSON fonctionne
SELECT 
    enonce,
    bonne_reponse,
    JSON_EXTRACT(options, '$.A') AS option_A,
    JSON_EXTRACT(options, '$.B') AS option_B
FROM question
WHERE evaluation_id = @test_eval_id;

-- Test 4 : Nettoyer
DELETE FROM question WHERE evaluation_id = @test_eval_id;
DELETE FROM evaluation WHERE id = @test_eval_id;
```

**✅ Si tous les tests passent → Migration réussie !**

---

## 🔄 Script Complet de Migration

```sql
-- SCRIPT COMPLET DE MIGRATION
-- À exécuter dans phpMyAdmin ou MySQL Workbench

USE evaluations_db;

-- 1. Sauvegarder les données (optionnel)
-- CREATE TABLE backup_evaluation AS SELECT * FROM evaluation;
-- CREATE TABLE backup_question AS SELECT * FROM question;
-- CREATE TABLE backup_tentative AS SELECT * FROM tentative;

-- 2. Supprimer les tables techniques
DROP TABLE IF EXISTS tentative_reponses;
DROP TABLE IF EXISTS question_options;

-- 3. Modifier table question
ALTER TABLE question 
DROP COLUMN IF EXISTS choix_a,
DROP COLUMN IF EXISTS choix_b,
DROP COLUMN IF EXISTS choix_c,
DROP COLUMN IF EXISTS choix_d;

ALTER TABLE question 
MODIFY COLUMN bonne_reponse VARCHAR(500) NOT NULL;

ALTER TABLE question 
ADD COLUMN IF NOT EXISTS options JSON AFTER bonne_reponse;

-- 4. Modifier table tentative
ALTER TABLE tentative 
ADD COLUMN IF NOT EXISTS questions_ids JSON AFTER user_id;

ALTER TABLE tentative 
MODIFY COLUMN reponses JSON;

-- 5. Nettoyer les données incohérentes
DELETE FROM tentative WHERE questions_ids IS NULL;
DELETE FROM question WHERE options IS NULL;

-- 6. Vérifier
SHOW TABLES;
DESCRIBE question;
DESCRIBE tentative;

SELECT 'Migration terminée avec succès !' AS status;
```

---

## 📊 Comparaison Avant/Après Migration

| Élément | Avant | Après |
|---------|-------|-------|
| **Tables** | evaluation, question, tentative, question_options, tentative_reponses (5) | evaluation, question, tentative (3) |
| **question.choix_a/b/c/d** | 4 colonnes | ❌ Supprimé |
| **question.options** | ❌ | ✅ JSON |
| **question.bonne_reponse** | VARCHAR(1) | VARCHAR(500) |
| **tentative.questions_ids** | ❌ | ✅ JSON |
| **tentative.reponses** | Table séparée | ✅ JSON |

---

## ⚠️ Notes Importantes

### Pour MySQL 5.7+ 
JSON est supporté nativement. Pas de problème.

### Pour MySQL < 5.7
Remplacer `JSON` par `TEXT` dans les scripts :
```sql
ALTER TABLE question 
ADD COLUMN IF NOT EXISTS options TEXT AFTER bonne_reponse;
```

Mais MySQL 5.7+ est **fortement recommandé** pour profiter des fonctionnalités JSON.

### Pour MariaDB 10.2+
Utiliser `LONGTEXT` au lieu de `JSON` :
```sql
ALTER TABLE question 
ADD COLUMN IF NOT EXISTS options LONGTEXT AFTER bonne_reponse;
```

---

## ✅ Checklist Post-Migration

- [ ] Tables `question_options` et `tentative_reponses` supprimées
- [ ] Table `question` a colonne `options` JSON
- [ ] Table `question` a `bonne_reponse` VARCHAR(500)
- [ ] Table `tentative` a colonne `questions_ids` JSON
- [ ] Table `tentative` a colonne `reponses` JSON
- [ ] Anciennes données nettoyées (tentatives sans questions_ids)
- [ ] Test d'insertion avec JSON fonctionne
- [ ] MS4 démarre sans erreur Hibernate
- [ ] Endpoints CRUD `POST /questions` acceptent JSON `options`

---

## 🆘 En Cas de Problème

### Erreur : "Unknown column 'options' in 'field list'"
→ La migration n'a pas été exécutée. Relancer le script complet.

### Erreur : "Invalid JSON text"
→ Vérifier le format JSON : `{"A": "texte", "B": "texte"}` (guillemets doubles)

### Erreur Hibernate : "Table 'tentative_reponses' doesn't exist"
→ Vérifier que `Tentative.java` utilise bien `@JdbcTypeCode(SqlTypes.JSON)` et non `@ElementCollection`

### Les anciennes données sont perdues
→ Restaurer depuis backup :
```sql
INSERT INTO evaluation SELECT * FROM backup_evaluation;
INSERT INTO question SELECT * FROM backup_question;
-- (Mais il faudra migrer manuellement les options vers JSON)
```

---

**🎉 Migration terminée ! La base est maintenant simplifiée et conforme à la présentation.**
