# 📚 Documentation MS4-Évaluations - SkillForge

Bienvenue dans la documentation complète du microservice **MS4-Évaluations**.

---

## 🚀 Par Où Commencer ?

### Pour tester rapidement (10 minutes)

➡️ **[DEMARRAGE-RAPIDE.md](DEMARRAGE-RAPIDE.md)**  
Guide ultra-rapide pour tester MS4 en Swagger UI en 10 minutes.

### Pour comprendre les changements de base de données

➡️ **[00-LIRE-EN-PREMIER.md](00-LIRE-EN-PREMIER.md)**  
Vue d'ensemble des changements et simplification de la BDD.

---

## 📖 Documentation par Catégorie

### 🏗️ Architecture et Conception

| Document | Description |
|----------|-------------|
| **[DATABASE-SIMPLIFICATION.md](DATABASE-SIMPLIFICATION.md)** | Explication complète de la simplification de la BDD (3 tables avec colonnes JSON) |
| **[CLASS-DIAGRAM-SIMPLIFIED.md](CLASS-DIAGRAM-SIMPLIFIED.md)** | Diagramme de classes Mermaid du modèle simplifié |
| **[CHANGES-SUMMARY-FR.md](CHANGES-SUMMARY-FR.md)** | Comparaison détaillée avant/après de tous les changements |

---

### 🧪 Tests et Validation

| Document | Description |
|----------|-------------|
| **[DEMARRAGE-RAPIDE.md](DEMARRAGE-RAPIDE.md)** | ⚡ **START HERE** - Guide de test rapide (10 min) |
| **[TEST-SWAGGER-COMPLET.md](TEST-SWAGGER-COMPLET.md)** | Guide complet de test avec Swagger UI (tous les endpoints avec bodies JSON) |
| **[TEST-COMPLET-MS4.md](TEST-COMPLET-MS4.md)** | Tests approfondis avec SQL, RabbitMQ et scénarios complets |
| **[VERIFICATION-DATABASE.md](VERIFICATION-DATABASE.md)** | Vérification visuelle de la structure BDD (3 tables, JSON OK) |

---

### 🔧 Migration et Mise à Jour

| Document | Description |
|----------|-------------|
| **[MIGRATION-SQL.md](MIGRATION-SQL.md)** | Scripts SQL pour migrer depuis l'ancienne structure (5 tables → 3 tables) |

---

## 🗂️ Structure de la Documentation

```
Documentation/
├── README.md                        ← Vous êtes ici
│
├── 🚀 Démarrage Rapide
│   ├── DEMARRAGE-RAPIDE.md          ← Guide de test rapide (10 min)
│   └── 00-LIRE-EN-PREMIER.md        ← Vue d'ensemble des changements
│
├── 🧪 Tests
│   ├── TEST-SWAGGER-COMPLET.md      ← Test complet Swagger UI
│   ├── TEST-COMPLET-MS4.md          ← Tests avancés (SQL, RabbitMQ)
│   └── VERIFICATION-DATABASE.md     ← Vérification structure BDD
│
├── 🏗️ Architecture
│   ├── DATABASE-SIMPLIFICATION.md   ← Explication simplification
│   ├── CLASS-DIAGRAM-SIMPLIFIED.md  ← Diagramme de classes
│   └── CHANGES-SUMMARY-FR.md        ← Comparaison avant/après
│
└── 🔧 Migration
    └── MIGRATION-SQL.md             ← Scripts de migration SQL
```

---

## 🎯 Workflow Recommandé

### 1️⃣ Première Installation

1. Lire **[00-LIRE-EN-PREMIER.md](00-LIRE-EN-PREMIER.md)** (5 min)
2. Suivre **[DEMARRAGE-RAPIDE.md](DEMARRAGE-RAPIDE.md)** (10 min)
3. Vérifier avec **[VERIFICATION-DATABASE.md](VERIFICATION-DATABASE.md)** (5 min)

**Temps total** : 20 minutes

---

### 2️⃣ Tests Approfondis

4. Suivre **[TEST-SWAGGER-COMPLET.md](TEST-SWAGGER-COMPLET.md)** (30 min)
5. Exécuter **[TEST-COMPLET-MS4.md](TEST-COMPLET-MS4.md)** (20 min)

**Temps total** : 50 minutes

---

### 3️⃣ Comprendre l'Architecture

6. Lire **[DATABASE-SIMPLIFICATION.md](DATABASE-SIMPLIFICATION.md)** (10 min)
7. Consulter **[CLASS-DIAGRAM-SIMPLIFIED.md](CLASS-DIAGRAM-SIMPLIFIED.md)** (5 min)
8. Lire **[CHANGES-SUMMARY-FR.md](CHANGES-SUMMARY-FR.md)** (10 min)

**Temps total** : 25 minutes

---

### 4️⃣ Migration (si nécessaire)

9. Appliquer **[MIGRATION-SQL.md](MIGRATION-SQL.md)** (variable selon les données)

---

## 📋 Points Clés à Retenir

### ✅ Simplification de la Base de Données

- **3 tables seulement** : `evaluation`, `question`, `tentative`
- **Colonnes JSON** : `question.options`, `tentative.questions_ids`, `tentative.reponses`
- **PAS** de tables intermédiaires : `question_options`, `tentative_reponses` supprimées

### ✅ Endpoints CRUD

- **Evaluation** : CRUD complet (TEACHER seulement)
- **Question** : CRUD complet (TEACHER seulement)
- **Tentative** : PAS de CRUD (table technique, 3 endpoints uniquement)

### ✅ Sécurité

- **Keycloak OAuth2** : JWT avec rôles TEACHER / STUDENT
- **TEACHER** : CRUD complet sur Évaluations et Questions
- **STUDENT** : Lecture + Génération/Soumission/Correction de tentatives

### ✅ Validation Stricte (corriger)

- Score calculé **UNIQUEMENT** sur les questions dans `questions_ids`
- Retourne **400 BAD REQUEST** si réponse pour une question non tirée
- Réponse manquante = 0 points (pas d'erreur)

---

## 🔗 Liens Rapides

| Besoin | Document |
|--------|----------|
| Tester rapidement | [DEMARRAGE-RAPIDE.md](DEMARRAGE-RAPIDE.md) |
| Comprendre la simplification | [DATABASE-SIMPLIFICATION.md](DATABASE-SIMPLIFICATION.md) |
| Tester tous les endpoints | [TEST-SWAGGER-COMPLET.md](TEST-SWAGGER-COMPLET.md) |
| Vérifier la BDD | [VERIFICATION-DATABASE.md](VERIFICATION-DATABASE.md) |
| Migrer depuis ancienne structure | [MIGRATION-SQL.md](MIGRATION-SQL.md) |
| Voir le diagramme de classes | [CLASS-DIAGRAM-SIMPLIFIED.md](CLASS-DIAGRAM-SIMPLIFIED.md) |

---

## 🛠️ Infrastructure Requise

- **Java 17+**
- **Docker Desktop** (MySQL, RabbitMQ, Keycloak)
- **IntelliJ IDEA** (ou autre IDE)
- **Maven** (pour build)

---

## 📦 Technologies Utilisées

| Technologie | Version | Usage |
|-------------|---------|-------|
| Spring Boot | 3.2.5 | Framework principal |
| Spring Security | 6.x | Sécurité OAuth2 + JWT |
| Hibernate | 6.x | ORM avec support JSON natif |
| MySQL | 8.x | Base de données (type JSON) |
| RabbitMQ | 3.x | Messaging asynchrone |
| Keycloak | 24.x | Serveur d'authentification |
| OpenFeign | - | Communication REST inter-microservices |
| Swagger UI | 3.x | Documentation API interactive |

---

## 🆘 Problèmes Courants

### MS4 ne démarre pas

➡️ Vérifier que Docker Desktop est démarré  
➡️ Vérifier que MySQL est accessible sur port 3306  
➡️ Consulter les logs IntelliJ (onglet Console)

### "Unauthorized" dans Swagger

➡️ Token expiré (durée de vie : 5 min)  
➡️ Redemander un token avec le script PowerShell  
➡️ Vérifier que le token est collé dans **Authorize** avec `Bearer `

### "400 Bad Request: Question not in attempt"

➡️ **C'est normal** : validation stricte activée  
➡️ Vérifier que l'ID de question dans `soumettre()` est dans `questions_ids`  
➡️ Consulter [TEST-SWAGGER-COMPLET.md](TEST-SWAGGER-COMPLET.md) section **corriger()**

### Tables `question_options` encore présentes

➡️ Supprimer la base : `DROP DATABASE evaluations_db;`  
➡️ Recréer : `CREATE DATABASE evaluations_db;`  
➡️ Redémarrer MS4 (Hibernate recrée les tables)

---

## 📞 Contacts et Support

Pour plus d'informations sur le projet SkillForge :
- **Projet** : SkillForge - Plateforme de gestion de formations
- **Microservice** : MS4-Évaluations (port 8084)
- **Package** : `com.skillforge.evaluations`
- **Base de données** : `evaluations_db`

---

## 🎓 Contributeurs

Documentation créée pour le projet **SkillForge** dans le cadre de la simplification de MS4-Évaluations.

---

## 📄 Licence

Projet académique - SkillForge 2024

---

## 🎉 Prêt à Commencer ?

➡️ **[DEMARRAGE-RAPIDE.md](DEMARRAGE-RAPIDE.md)** - Commence ici !

**Bon courage !** 💪
