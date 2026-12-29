# MS1 Catalogue — guide d'intégration pour l'équipe

Tout ce dont MS3, MS6, l'API Gateway et Angular ont besoin pour parler au catalogue.

## 1. Identité du service

| Élément | Valeur |
|---|---|
| Nom Eureka / `spring.application.name` | `ms-catalogue` (affiché `MS-CATALOGUE` dans le dashboard) |
| Port | **8090** (plage de l'équipe : 8090 – 8095) |
| Base privée | `catalogue_db` (MySQL) |
| Exchange RabbitMQ | `skillforge.events` (topic, durable) |
| Swagger UI | http://localhost:8090/swagger-ui.html |

Proposition de répartition de la plage : MS1 = 8090, MS2 = 8091, MS3 = 8092, MS4 = 8093, MS5 = 8094, MS6 = 8095
(l'API Gateway, Eureka 8761, Keycloak 8080 et RabbitMQ 5672 restent hors de la plage).

## 2. API Gateway (atelier « Implémentation API Gateway »)

**Configuration dynamique (recommandée, partie 3 de l'atelier)** — `application.yml` de la Gateway :

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: ms-catalogue
          uri: lb://ms-catalogue
          predicates:
            - Path=/api/v1/formations/**, /api/v1/modules/**, /api/v1/ressources/**, /api/v1/prerequis/**
```

**Configuration statique (partie 2, sans Eureka)** :

```java
.route("catalogue", r -> r.path("/api/v1/formations/**", "/api/v1/modules/**",
                                "/api/v1/ressources/**", "/api/v1/prerequis/**")
                          .uri("http://localhost:8090"))
```

> Ne **jamais** router `/internal/**` : ce contrat est réservé aux appels de service à service.

## 3. MS3 Ateliers → MS1 (OpenFeign, synchrone)

```java
@FeignClient(name = "ms-catalogue", path = "/internal/v1/formations")
public interface CatalogueClient {

    @GetMapping("/{id}/statut")
    StatutFormation statut(@PathVariable("id") UUID id);

    record StatutFormation(UUID id, String titre, String statut, int version, boolean publiee) { }
}
```

Points du cours à appliquer côté MS3 : `@EnableFeignClients`, timeouts (`connectTimeout: 2000`, `readTimeout: 3000`),
`ErrorDecoder` (404 → « formation inconnue », 503/timeout → 503 propre), circuit breaker + fallback.
L'appel doit transporter un JWT : soit le jeton de l'utilisateur (intercepteur `RequestInterceptor` qui recopie
`Authorization`), soit un jeton de service obtenu en **Client Credentials**.

Réponses de `GET /internal/v1/formations/{id}/statut` : `200` `{ "id", "titre", "statut", "version", "publiee" }`,
`404` si la formation n'existe pas, `401` sans jeton.

## 4. MS6 Feedbacks (FastAPI) → MS1 (REST Python)

```python
import httpx

def formation_publiee(formation_id: str, token: str) -> bool:
    r = httpx.get(f"http://localhost:8090/internal/v1/formations/{formation_id}/statut",
                  headers={"Authorization": f"Bearer {token}"}, timeout=3.0)
    r.raise_for_status()
    return r.json()["publiee"]
```

Pour découvrir l'adresse par Eureka depuis Python : bibliothèque `py-eureka-client` (cf. chapitre 4).

## 5. Événement `FormationPublished` (MS3 et MS6 sont consommateurs)

* exchange : `skillforge.events` — routing key : `formation.published` — message JSON persistant
* en-têtes : `messageId` = `eventId`, `eventType`, `eventVersion`
* corps (contrat v1) :

```json
{
  "eventId": "3f0c8e1e-5c52-4a53-9d0e-1d6f2d0b7e11",
  "eventType": "FormationPublished",
  "eventVersion": 1,
  "occurredAt": "2026-12-09T17:45:12.481Z",
  "formationId": "b7d3c0aa-7d1f-4f61-b8a6-4f5c1c0f3a10",
  "titre": "Java : les fondamentaux",
  "categorie": "Java",
  "niveau": "DEBUTANT",
  "version": 1,
  "nombreModules": 3,
  "prerequisObligatoires": []
}
```

**Règle du cours : c'est le consommateur qui déclare sa queue.** Exemple pour MS3 (Spring AMQP) :

```java
@Configuration
class RabbitConfig {
    @Bean TopicExchange events()          { return new TopicExchange("skillforge.events", true, false); }
    @Bean Queue ateliersFormationQueue()  { return QueueBuilder.durable("ms3.formation.published").build(); }
    @Bean Binding binding(Queue ateliersFormationQueue, TopicExchange events) {
        return BindingBuilder.bind(ateliersFormationQueue).to(events).with("formation.published");
    }
}

@Component
class FormationPublishedListener {
    @RabbitListener(queues = "ms3.formation.published")
    void on(FormationPublishedEvent event) {
        // IDEMPOTENCE : ignorer un eventId déjà traité (table processed_events),
        // et ignorer une version <= à celle déjà connue pour cette formation.
    }
}
```

> Si aucune queue n'est liée à l'exchange au moment de la publication, RabbitMQ jette le message : **déclarez vos
> queues avant la première publication** (démarrez MS3/MS6 une fois).
>
> Livraison « au moins une fois » : un message peut arriver deux fois, d'où l'idempotence par `eventId`.

## 6. Keycloak

* le catalogue lit les rôles dans `resource_access.<KEYCLOAK_CLIENT_ID>.roles` (défaut : client **`apiGateway`**, comme
  dans le cours) et dans `realm_access.roles`, en MAJUSCULES : `STUDENT`, `TEACHER`, `ORGANIZER`, `WORKSHOP_MANAGER`, `CERTIFIER`
  (+ `ADMIN` accepté comme super-utilisateur) ;
* permissions du MS1 : **lecture** pour tout utilisateur authentifié (les étudiants ne voient que les formations
  publiées) ; **écriture, analyse d'impact, prérequis** : `TEACHER` ou `ADMIN` ; **`/internal/v1/**`** : n'importe quel jeton valide ;
* si votre realm / client porte un autre nom : `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_CLIENT_ID`.
* le dossier `keycloak/skillforge-realm.json` crée un realm de démonstration avec les 5 rôles et deux utilisateurs
  (`teacher1` / `student1`) ; vous pouvez aussi tout configurer à la main comme dans l'atelier.

## 7. Angular

Appeler la Gateway (jamais le MS directement), avec `Authorization: Bearer <access_token>`. Les erreurs ont le format
RFC 9457 (`application/problem+json`) : `status`, `title`, `detail` et, pour les 400, la liste `errors`.
Les listes sont paginées : `{ content, page, size, totalElements, totalPages }`.
