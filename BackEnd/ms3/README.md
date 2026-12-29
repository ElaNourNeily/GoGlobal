# MS3 - Ateliers pratiques (SkillForge)

Independent Spring Boot 4.2.0 / Spring Cloud 2026.0.0 / Java 17 project.
H2 only, as requested. The database is persisted in ./data/ateliers.mv.db; tests use a separate in-memory H2 database. Start from this project folder to keep the database location consistent.

## Open and run

Open pom.xml in a new IntelliJ window, select Java 17 or newer, and reload Maven. The wrapper uses Maven 3.9.16 for IntelliJ compatibility.

Standalone development (no other services required):

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\corretto-17.0.18"
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'
```

Health: http://localhost:8083/actuator/health
Workshops: http://localhost:8083/api/v1/ateliers
Build and tests: `.\mvnw.cmd verify`

Integrated mode: start Eureka on 8761, API Gateway on 8080 and MS1 Catalogue, then run `.\mvnw.cmd spring-boot:run` without the local profile. MS3 registers as ms-ateliers and the existing gateway routes /api/v1/ateliers/** and /api/v1/reservations/** to it. Eureka URL can be overridden with EUREKA_URL; port with SERVER_PORT. To use H2 with Eureka before MS1 exists, set SKILLFORGE_CATALOGUE_VERIFICATION_ENABLED=false explicitly for development.

## REST APIs

- GET /api/v1/ateliers?page=0&size=20 : paginated list
- POST /api/v1/ateliers : create, HTTP 201 + Location
- GET, PATCH, DELETE /api/v1/ateliers/{id} : read, partial update, delete
- GET /api/v1/reservations?page=0&size=20 : paginated list
- POST /api/v1/reservations : book a workshop, HTTP 201 + Location
- GET, PATCH, DELETE /api/v1/reservations/{id} : read, change status, delete
- GET /internal/v1/ateliers/{id}/statut : PLANIFIE, EN_COURS or TERMINE from schedule

Example workshop body (replace dates with future values):

```json
{
  "titre": "Atelier Java",
  "formationRef": "11111111-1111-1111-1111-111111111111",
  "responsableId": "22222222-2222-2222-2222-222222222222",
  "salle": "Salle A",
  "debut": "2027-06-15T09:00:00",
  "fin": "2027-06-15T11:00:00",
  "capacite": 20
}
```

Reservation body: `{"atelierId":"<created-workshop-uuid>","etudiantId":"<student-uuid>"}`.
Cancellation PATCH: `{"statut":"ANNULEE"}`; reactivation: `{"statut":"CONFIRMEE"}`.
Dates are local date-times and should use the same timezone across clients and this server (Africa/Tunis for the prototype).

## Implemented rules and integration

- Required fields, positive capacity, future start and end after start.
- One reservation per student per workshop; reactivate an existing cancelled reservation instead of creating duplicates.
- Confirmed reservations cannot exceed capacity. Workshop row locking serializes booking/capacity operations; optimistic versions detect stale reservation updates.
- Cancelled reservations release a place. Workshop deletion is blocked while reservations remain.
- Creation checks MS1 through OpenFeign: GET /internal/v1/formations/{id}/statut. With no CATALOGUE_URL, ms-catalogue is resolved through Eureka. The proposed response contract is {"id":"<uuid>","statut":"PUBLIEE"}; align it with MS1 when implemented. Unavailable MS1 returns 503 rather than silently accepting a formation.
- 400 for invalid requests, 404 for missing records, 409 for business conflicts, 204 for successful deletion.

## Scope of this initial project

This is the MS3 CRUD foundation, not the complete final validation deliverable. A workshop owns a single time window (debut/fin), a room name and capacity; reservations reference atelierId directly. Capacity and explicit start/end are implementation additions to the presentation's simplified diagram.

Separate Salle/Creneau entities, automatic scheduling/room-conflict optimization, the /planifier and /replanifier business actions, attendance validation and RabbitMQ FormationPublished/WorkshopCompleted processing remain to implement. The time-derived TERMINE status is not proof of attendance and does not publish WorkshopCompleted.

Keycloak JWT validation and service-to-service authorization also remain to integrate. Student/responsible UUIDs are supplied directly only for the local prototype; derive or authorize them against authenticated identities when security is connected. The local profile explicitly bypasses MS1 verification and Eureka for standalone development.

References: SkillForge presentation (MS3 diagram and REST annex); https://spring.io/projects/spring-cloud-openfeign/

## Swagger UI

Open http://localhost:8083/swagger-ui.html after starting MS3. The OpenAPI JSON is at http://localhost:8083/v3/api-docs.
Expand an endpoint, choose **Try it out**, fill the request body and choose **Execute**.
Create an atelier first, then use its returned id as atelierId for a reservation. Use future debut/fin values.
For standalone testing, run with the local profile; in integrated mode, workshop creation requires MS1 formation verification.
Swagger is served directly by MS3; the API Gateway does not currently proxy these documentation paths.

For secured MS1 integration, activate the integration profile and set CATALOGUE_CLIENT_SECRET
to the Keycloak service-account secret. Set KEYCLOAK_TOKEN_URI and CATALOGUE_CLIENT_ID if your
realm or client differs. Configure MS1 to validate tokens from that same realm.
