# MS6 — Assistance, avis et réclamations (Laravel)

MS6 is the SkillForge feedback and complaints microservice. It runs Laravel 12 with MongoDB on PHP 8.2+ and is integrated with the existing Angular, Keycloak, Eureka, RabbitMQ and MS3 services.

## Start locally (Windows)

1. Start RabbitMQ, Keycloak, Eureka, API Gateway and MS3. Configure the other modules independently.
2. Start the local MongoDB replica set. The existing Windows installation can be started using Start-MongoDB.bat. On a fresh installation, install MongoDB Community and an appropriate PHP MongoDB extension, then initialize the development replica set (skillforge-rs).
3. Install Composer dependencies. The local project uses the private PHP 8.5.14 runtime in .local-runtime/php-8.5.14; system PHP with the MongoDB and sockets extensions is also supported. Copy .env.example to .env, generate the Laravel key, and run artisan ms6:mongo-setup. Only for SQLite fallback or tests, use artisan migrate.
4. Double-click Start-MS6.bat in the web project root; it checks MongoDB and starts the HTTP server and event worker. Keep the windows open.
5. Open Angular at http://localhost:4200, sign in, and choose Assistance. The gateway uses the Eureka service name ms-feedback-reclamations.

For manual local startup, start MongoDB first, then Start-MS6.bat. For an independently configured PHP installation, use PHP with MongoDB and sockets extensions. Run artisan ms6:mongo-status to verify the primary; artisan ms6:mongo-setup to create indexes; and artisan ms6:mongo-setup --import to import existing SQLite domain records without overwriting documents. Do not expose port 8087 or 27017 publicly.

## Functional workflow

- An authenticated learner posts, views, edits and deletes their own feedback. Rating is 1–5; the service classifies French/English sentiment using a lexical dictionary with negation and rating fallback (explainable baseline, not a trained ML model).
- Learners create complaints, consult their own tickets and their visible treatment history; they may withdraw an open complaint without deleting its audit history. The classifier suggests BASSE, NORMALE, HAUTE or URGENTE from wording and category. The administrator can correct the priority with a reason.
- The existing Keycloak ADMIN role handles complaints: OUVERTE → EN_COURS → RESOLUE → CLOTUREE. Resolution requires a response to the learner. Updates are recorded in the history. The admin may read feedback and aggregate satisfaction statistics.
- An optional workshop link is verified via MS3's internal REST endpoint /internal/v1/ateliers/{id}/statut. Workshop-specific feedback requires a confirmed attendance received from WorkshopCompleted; general feedback remains possible. No private cross-service database access.

## Data and security

The active MS6 domain database is MongoDB Community 8.0, database feedback_db, using the official PHP MongoDB extension and Laravel MongoDB integration. Feedback, complaints, complaint histories, workshop events, attendance snapshots and outbox events are stored in six indexed MongoDB collections. A single-member localhost development replica set permits atomic complaint/outbox transactions. SQLite is retained solely as an isolated fallback and migration source; the test suite explicitly uses an in-memory SQLite database or a dedicated disposable MongoDB test database.

MS6 independently verifies the Keycloak RS256 signature, issuer, audience and token expiration. It takes subject and admin role from verified JWT claims, not request body or X-User-Id. Only the record owner or administrator can read a complaint/history. No account, password or identity database is shared. On the frontend, UUIDs, backend errors and technical routing details are not displayed.

## RabbitMQ and integrations

- Shared exchange: skillforge.events.
- Durable queue: skillforge.ms6.workshops.v1, binding workshop.completed.
- WorkshopCompleted v1 is validated, deduplicated by eventId, and attendance snapshots are stored before ACK.
- ComplaintCreated and ComplaintResolved use routing keys complaint.created and complaint.resolved. A transactional outbox stores the event with the complaint transaction, then a worker publishes persistent messages with broker confirms and marks them sent. Delivery is at-least-once, so eventId enables consumer deduplication. No text or user identity is included in the event.
- The worker also registers/renews Eureka discovery every 25 seconds after checking /up.

## Endpoints (through Gateway, Bearer token required)

| Method | Path |
| --- | --- |
| GET / POST | /api/v1/feedbacks |
| GET / PATCH / DELETE | /api/v1/feedbacks/{id} |
| GET | /api/v1/feedbacks/ateliers |
| GET | /api/v1/feedbacks/statistiques (admin) |
| GET / POST | /api/v1/reclamations |
| GET | /api/v1/reclamations/ateliers |
| GET / PATCH / DELETE (withdraw) | /api/v1/reclamations/{id} |
| PATCH | /api/v1/reclamations/{id}/traitement (admin) |
| GET | /api/v1/historique-traitements/{id} |

All real credentials, .env, local SQLite database, vendor dependencies and generated runtime files are excluded from Git.

## Verified local demonstration
Two clearly labeled fictional feedback records and two complaints were submitted through Gateway using the demo student account. A complaint was linked to the existing Angular workshop via MS3 REST, moved to in progress and resolved by an administrator, and the three complaint events were published with broker confirms. A student was denied admin treatment; no private user data appears in the UI. The real WorkshopCompleted queue was declared and its idempotent consumption is covered by the isolated tests.

## MongoDB verification
See the data in MongoDB Compass using mongodb://127.0.0.1:27017/?replicaSet=skillforge-rs and database feedback_db. The complete suite can run against actual MongoDB with MS6_TEST_MONGO=1; each test provisions an isolated feedback_ms6_test_* database. Production/domain database feedback_db is never reset by tests. The supplied runtime, database files and any backups are excluded from Git.
