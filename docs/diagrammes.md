# MS1 Catalogue — diagrammes

Ces diagrammes sont à copier dans `Documentation/Diagrams/` du dépôt SkillForge (Mermaid : affichés directement par GitHub).

## Diagramme de classes (données propres au service)

```mermaid
classDiagram
    direction LR
    class Formation {
        -UUID id
        -String titre
        -String description
        -NiveauFormation niveau
        -String categorie
        -Integer dureeEstimeeHeures
        -EtatFormation statut
        -int version
        -Integer versionPubliee
        -Instant datePublication
        +publier()
        +archiver()
        +ajouterModule()
        +reordonnerModules()
    }
    class Module {
        -UUID id
        -UUID formationId
        -String titre
        -String description
        -int ordre
        +reordonner()
    }
    class Ressource {
        -UUID id
        -UUID moduleId
        -TypeRessource type
        -String titre
        -String url
        -Integer dureeMinutes
        +remplacer()
    }
    class Prerequis {
        -UUID id
        -UUID formationId
        -UUID requisId
        -boolean obligatoire
        +detecterCycle()
    }
    class FormationVersion {
        -UUID formationId
        -int version
        -String snapshot
    }
    class OutboxEvent {
        -UUID id
        -String eventType
        -String payload
        -Instant publishedAt
    }
    class EtatFormation {
        <<enumeration>>
        BROUILLON
        PUBLIEE
        ARCHIVEE
    }
    class TypeRessource {
        <<enumeration>>
        VIDEO
        PDF
        DOCUMENT
        LIEN
        QUIZ
        CODE
    }
    Formation "1" --> "0..*" Module : contient
    Module "1" --> "0..*" Ressource : contient
    Formation "1" --> "0..*" Prerequis : exige
    Prerequis "0..*" --> "1" Formation : requis
    Formation "1" ..> "0..*" FormationVersion : versionne
    Formation ..> OutboxEvent : publie FormationPublished
    Formation --> EtatFormation
    Ressource --> TypeRessource
```

## Cycle de vie d'une formation

```mermaid
stateDiagram-v2
    [*] --> BROUILLON : POST /formations
    BROUILLON --> PUBLIEE : POST /publication (contenu complet, prérequis publiés, graphe acyclique)
    PUBLIEE --> PUBLIEE : modification (version+1) puis re-publication
    BROUILLON --> ARCHIVEE : POST /archivage
    PUBLIEE --> ARCHIVEE : POST /archivage
    BROUILLON --> [*] : DELETE (brouillon uniquement)
```

## Séquence : publication et diffusion (asynchrone)

```mermaid
sequenceDiagram
    participant T as Enseignant (Angular)
    participant G as API Gateway
    participant C as MS1 Catalogue
    participant DB as catalogue_db
    participant R as RabbitMQ (skillforge.events)
    participant A as MS3 Ateliers
    participant F as MS6 Feedbacks
    T->>G: POST /api/v1/formations/{id}/publication (JWT)
    G->>G: valide le JWT (Keycloak)
    G->>C: route lb://ms-catalogue
    C->>C: contrôle rôle TEACHER, contenu, prérequis, cycle
    C->>DB: statut=PUBLIEE + instantané + ligne outbox (1 transaction)
    C-->>T: 200 PUBLIEE
    Note over C,R: plus tard, OutboxRelay (planificateur)
    C->>R: FormationPublished (routing key formation.published, eventId)
    R-->>A: queue de MS3
    R-->>F: queue de MS6
```

## Séquence : vérification synchrone par MS3 (OpenFeign)

```mermaid
sequenceDiagram
    participant H as Responsable atelier
    participant A as MS3 Ateliers
    participant E as Eureka
    participant C as MS1 Catalogue
    H->>A: créer un atelier (formationRef)
    A->>E: où est ms-catalogue ? (cache local)
    A->>C: GET /internal/v1/formations/{id}/statut (JWT de service)
    C-->>A: 200 {statut: PUBLIEE, publiee: true}
    A-->>H: 201 atelier créé
    Note over A,C: si MS1 est arrêté : 503 côté MS3 (timeout court + circuit breaker)
```
