# 📊 Diagramme de Classes Simplifié - MS4 Évaluations

Diagramme conforme à la présentation du projet.

---

## 🎨 Diagramme Mermaid

```mermaid
classDiagram
    class Evaluation {
        <<Table avec CRUD>>
        +UUID id
        +String titre
        +String description
        +UUID formationRef
        +EvaluationStatut statut
        +Integer dureeMinutes
        +Double scoreMinimum
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
        +List~Question~ questions
    }

    class Question {
        <<Table avec CRUD>>
        +UUID id
        +Evaluation evaluation
        +String enonce
        +String bonneReponse [VARCHAR 500]
        +Map~String,String~ options [JSON]
        +Integer ordre
        +Double points
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
    }

    class Tentative {
        <<Table technique, SANS CRUD>>
        +UUID id
        +UUID evaluationId
        +UUID userId [from JWT]
        +List~String~ questionsIds [JSON]
        +Map~String,String~ reponses [JSON]
        +Double score
        +TentativeStatut statut
        +LocalDateTime dateDebut
        +LocalDateTime dateFin
    }

    class EvaluationStatut {
        <<enumeration>>
        BROUILLON
        PUBLIEE
        ARCHIVEE
    }

    class TentativeStatut {
        <<enumeration>>
        EN_COURS
        CORRIGEE
        VALIDEE
    }

    Evaluation "1" --> "*" Question : contient
    Evaluation "1" ..> "*" Tentative : référence (evaluationId)
    Question "*" ..> "1" Tentative : références dans questions_ids
    Evaluation --> EvaluationStatut : utilise
    Tentative --> TentativeStatut : utilise

    note for Evaluation "✅ Endpoints CRUD complets\nPOST/GET/PATCH/DELETE"
    note for Question "✅ Endpoints CRUD complets\nPOST/GET/PATCH/DELETE"
    note for Tentative "⚠️ PAS de CRUD\nSeulement :\n- POST /evaluations/{id}/generer\n- POST /tentatives/{id}/soumettre\n- POST /tentatives/{id}/corriger"
```

---

## 📝 Description des Classes

### 1. Evaluation (Table principale avec CRUD)

**Rôle** : Représente une évaluation pédagogique (examen ou test).

**Attributs clés** :
- `formationRef` : UUID vers MS1-Catalogue (pas de FK inter-services)
- `statut` : BROUILLON → PUBLIEE → ARCHIVEE
- `scoreMinimum` : Seuil de réussite (en pourcentage 0-100)

**Endpoints CRUD** :
- ✅ `POST /api/v1/evaluations` - Créer
- ✅ `GET /api/v1/evaluations` - Lister
- ✅ `GET /api/v1/evaluations/{id}` - Consulter
- ✅ `PATCH /api/v1/evaluations/{id}` - Modifier
- ✅ `DELETE /api/v1/evaluations/{id}` - Supprimer (si BROUILLON)

**Relations** :
- 1 Evaluation → N Questions (cascade ALL, orphanRemoval)

---

### 2. Question (Table principale avec CRUD)

**Rôle** : Question à choix multiples d'une évaluation.

**Attributs clés** :
- `options` : **Colonne JSON** `{"A": "texte", "B": "texte", "C": "texte"}`
- `bonneReponse` : **VARCHAR(500)** - peut être "A", "B", "C" OU un texte libre
- `ordre` : Position dans le questionnaire (1, 2, 3...)
- `points` : Nombre de points (pondération)

**Endpoints CRUD** :
- ✅ `POST /api/v1/questions` - Créer
- ✅ `GET /api/v1/questions` - Lister
- ✅ `GET /api/v1/questions/{id}` - Consulter
- ✅ `PATCH /api/v1/questions/{id}` - Modifier
- ✅ `DELETE /api/v1/questions/{id}` - Supprimer

**Relations** :
- N Questions → 1 Evaluation (FK `evaluation_id`)

---

### 3. Tentative (Table TECHNIQUE, PAS de CRUD)

**Rôle** : Tentative d'un étudiant sur une évaluation (créée/mise à jour automatiquement).

**Attributs clés** :
- `userId` : UUID extrait du JWT (claim `sub`) quand sécurité activée
- `questionsIds` : **Colonne JSON** `["uuid1", "uuid2", "uuid3"]` - Liste ordonnée des questions tirées
- `reponses` : **Colonne JSON** `{"uuid1": "A", "uuid2": "B"}` - Map questionId → réponse
- `score` : Pourcentage 0-100 (calculé par `corriger()`)
- `statut` : EN_COURS → CORRIGEE → VALIDEE

**⚠️ PAS d'endpoints CRUD standards** :
- ❌ Pas de `POST /api/v1/tentatives` (création manuelle interdite)
- ❌ Pas de `GET /api/v1/tentatives` (liste complète interdite)
- ❌ Pas de `DELETE /api/v1/tentatives` (suppression interdite)

**✅ Endpoints techniques uniquement** :
- `POST /api/v1/evaluations/{id}/generer` → Crée tentative + remplit `questionsIds`
- `POST /api/v1/tentatives/{id}/soumettre` → Remplit `reponses`
- `POST /api/v1/tentatives/{id}/corriger` → Calcule `score`, met à jour `statut`

**Relations** :
- N Tentatives → 1 Evaluation (via `evaluationId`, pas de FK)
- N Tentatives → N Questions (via `questionsIds` JSON, pas de FK)

---

## 🔗 Relations et Clés Étrangères

### Relations avec FK (Foreign Key)

```sql
-- Seule FK dans la base
ALTER TABLE question 
ADD CONSTRAINT fk_question_evaluation 
FOREIGN KEY (evaluation_id) REFERENCES evaluation(id);
```

**Raison** : Question appartient à Evaluation (cascade delete).

### Relations SANS FK (Référence UUID simple)

1. **Tentative → Evaluation** : `tentative.evaluation_id` (UUID, pas de FK)
   - Raison : Éviter les contraintes de suppression complexes
   
2. **Tentative → Question** : `tentative.questions_ids` (JSON, pas de FK)
   - Raison : Liste dynamique, pas de relation JPA classique

3. **Evaluation → Formation (MS1)** : `evaluation.formation_ref` (UUID, pas de FK)
   - Raison : MS1 est une base différente (pas de FK inter-services)

4. **Tentative → User (Keycloak)** : `tentative.user_id` (UUID, pas de FK)
   - Raison : Keycloak est une base externe

---

## 📊 Diagramme de Table (Structure SQL)

```
┌────────────────────────────────────────┐
│          EVALUATION (CRUD)             │
├────────────────────────────────────────┤
│ PK: id (UUID)                          │
│     titre                              │
│     description                        │
│     formation_ref (UUID → MS1)         │
│     statut (ENUM)                      │
│     duree_minutes                      │
│     score_minimum                      │
│     created_at, updated_at             │
└────────────────────────────────────────┘
              │
              │ 1:N (FK)
              ▼
┌────────────────────────────────────────┐
│          QUESTION (CRUD)               │
├────────────────────────────────────────┤
│ PK: id (UUID)                          │
│ FK: evaluation_id (UUID)               │
│     enonce                             │
│     bonne_reponse (VARCHAR 500)        │
│     options (JSON)  ← {"A":".."}       │
│     ordre                              │
│     points                             │
│     created_at, updated_at             │
└────────────────────────────────────────┘

              ▲
              │ N:1 (référence UUID, pas FK)
              │
┌────────────────────────────────────────┐
│      TENTATIVE (Technique, PAS CRUD)   │
├────────────────────────────────────────┤
│ PK: id (UUID)                          │
│     evaluation_id (UUID)               │
│     user_id (UUID → Keycloak)          │
│     questions_ids (JSON)  ← ["uuid"]   │
│     reponses (JSON)  ← {"uuid":"A"}    │
│     score                              │
│     statut (ENUM)                      │
│     date_debut, date_fin               │
└────────────────────────────────────────┘
```

---

## 🎯 Points Clés

### Tables avec CRUD complet (2 tables)
1. ✅ **Evaluation** - Gestion complète des évaluations
2. ✅ **Question** - Gestion complète des questions

### Tables techniques (1 table)
3. ⚠️ **Tentative** - Créée/mise à jour automatiquement par les algorithmes
   - Pas de POST/GET/DELETE classiques
   - Gérée uniquement par `generer()`, `soumettre()`, `corriger()`

### Pas de tables `@ElementCollection` inutiles
- ❌ `question_options` (supprimée → remplacée par JSON `options`)
- ❌ `tentative_reponses` (supprimée → remplacée par JSON `reponses`)

---

## 🧪 Exemple de Flux Complet

```mermaid
sequenceDiagram
    participant T as TEACHER
    participant MS4
    participant DB

    T->>MS4: POST /evaluations
    MS4->>DB: INSERT INTO evaluation
    
    T->>MS4: POST /questions (x3)
    MS4->>DB: INSERT INTO question (x3)
    
    T->>MS4: PATCH /evaluations/{id} (statut=PUBLIEE)
    MS4->>DB: UPDATE evaluation SET statut=PUBLIEE
    
    participant S as STUDENT
    
    S->>MS4: POST /evaluations/{id}/generer
    MS4->>DB: SELECT questions WHERE evaluation_id=...
    MS4->>DB: INSERT INTO tentative (questions_ids=JSON)
    MS4-->>S: Questionnaire (sans bonneReponse)
    
    S->>MS4: POST /tentatives/{id}/soumettre (reponses)
    MS4->>DB: UPDATE tentative SET reponses=JSON
    
    S->>MS4: POST /tentatives/{id}/corriger
    MS4->>DB: SELECT questions WHERE id IN questions_ids
    MS4->>MS4: Calculer score
    MS4->>DB: UPDATE tentative SET score, statut=VALIDEE
    MS4->>RabbitMQ: Publish AssessmentValidated
    MS4-->>S: score=85.0, statut=VALIDEE
```

---

## 📚 Légende

| Symbole | Signification |
|---------|---------------|
| `<<Table avec CRUD>>` | Table principale avec endpoints POST/GET/PATCH/DELETE |
| `<<Table technique, SANS CRUD>>` | Table gérée automatiquement, pas d'endpoints CRUD |
| `[JSON]` | Colonne de type JSON MySQL natif |
| `[VARCHAR 500]` | Taille étendue (au lieu de VARCHAR(1)) |
| `→` | Référence UUID simple (pas de FK) |
| `─>` | Foreign Key (FK) avec constraint |

---

**🎉 Structure simplifiée et conforme à la présentation !**
