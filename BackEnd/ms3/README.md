# MS3 - Ateliers pratiques (SkillForge)

Independent Spring Boot 4.2.0 / Spring Cloud 2026.0.0 / Java 17 project.
H2 only, as requested. The database is persisted in ./data/ateliers.mv.db; tests use a separate in-memory H2 database. Start from this project folder to keep the database location consistent.

## Open and run

Open pom.xml in a new IntelliJ window, select Java 17 or newer, and reload Maven. The wrapper uses Maven 3.9.16 for IntelliJ compatibility.

Local development is the default. Open this Maven module in IntelliJ and run
`AteliersApplication.main()` with the MS3 module as the working directory. Start
RabbitMQ on port 5672 to use messaging and Eureka on port 8761 to see MS3 registered. Swagger and H2 run with MS3. MS1 and Keycloak are bypassed for local testing.

The equivalent PowerShell launch:

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\corretto-17.0.18"
.\mvnw.cmd spring-boot:run
```

Health: http://localhost:8083/actuator/health
Workshops: http://localhost:8083/api/v1/ateliers
Build and tests: `.\mvnw.cmd verify`

Integrated mode: start Eureka on 8761, API Gateway on 8080 and MS1 Catalogue, then run `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=integration'` or select the `integration` profile in IntelliJ. MS3 registers as ms-ateliers and the existing gateway routes /api/v1/ateliers/** and /api/v1/reservations/** to it. Eureka URL can be overridden with EUREKA_URL; port with SERVER_PORT. To use H2 with Eureka before MS1 exists, set SKILLFORGE_CATALOGUE_VERIFICATION_ENABLED=false explicitly for development.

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

## Planning and attendance

With the local profile, the service listens on 127.0.0.1 and accepts requests without
a Keycloak token. Use that profile for standalone functional testing.

1. Create a room with POST /api/v1/salles and a body such as
   {"nom":"Salle Java","capacite":24}. List or read rooms with GET, edit with
   PUT /api/v1/salles/{id}, and delete unused rooms with DELETE.
2. Create an atelier with the existing API. Call POST /api/v1/ateliers/{id}/planifier
   with candidate periods, for example
   {"plages":[{"debut":"2027-06-15T09:00:00","fin":"2027-06-15T11:00:00"}]}.
   MS3 takes the earliest feasible period and the smallest available room that
   fits the configured workshop capacity. It returns 409 if no candidate fits.
3. Read the assigned slot at GET /api/v1/ateliers/{id}/creneau or
   GET /api/v1/creneaux/{id}. POST /api/v1/ateliers/{id}/replanifier accepts the same
   body, excludes the cancelled room and time combination, and keeps the existing
   slot ID and reservations. A failed search preserves the current assignment.
   Each atelier has one active slot. Existing bookings by atelierId continue to
   work and are associated with the slot once it is assigned.
4. After the workshop ends, PUT /api/v1/ateliers/{id}/presences accepts
   {"presents":["<student-uuid>"]}. Use an empty array when nobody attended.
   Only confirmed students can be listed. Other confirmed students are marked
   absent. An identical request can be retried, and finalized attendance is
   preserved on the reservation records.

Attendance validation stores the result and a WorkshopCompleted event in the same
database transaction. Repeating the same attendance request does not enqueue a second
event. Both the default local profile and the integration profile enable delivery. Bind a
test consumer queue before validating attendance against your local broker.

WorkshopCompleted v1 is JSON with eventId, version, atelierId, formationId,
completedAt (local date-time) and participantIds (present student IDs only).
The default topic exchange is skillforge.events and the routing key is
workshop.completed. Confirm the contract with MS5 and MS6 and bind one queue per
consumer. Pending events retry when delivery cannot be confirmed or is unroutable.
Consumers should deduplicate by eventId if RabbitMQ receives a retry after an
uncertain confirmation. Keycloak role enforcement is separate integration work.

## Swagger UI

Open http://localhost:8083/swagger-ui.html after starting MS3. The OpenAPI JSON is at http://localhost:8083/v3/api-docs.
Expand an endpoint, choose **Try it out**, fill the request body and choose **Execute**.
Create an atelier first, then use its returned id as atelierId for a reservation. Use future debut/fin values.
For standalone testing, run with the local profile; in integrated mode, workshop creation requires MS1 formation verification.
Swagger is served directly by MS3; the API Gateway does not currently proxy these documentation paths.

For secured MS1 integration, activate the integration profile and set CATALOGUE_CLIENT_SECRET
to the Keycloak service-account secret. Set KEYCLOAK_TOKEN_URI and CATALOGUE_CLIENT_ID if your
realm or client differs. Configure MS1 to validate tokens from that same realm.

## Code layout

- `web` contains the HTTP controllers and error handling.
- `dto` groups validated request and response records by resource.
- `atelier` owns workshop, room, slot and reservation rules, persistence and DTO mapping.
- `catalogue` contains the MS1 REST client and publication listener.
- `config` contains Spring Security and OpenAPI configuration.

Tests follow the packages of the code they exercise.
