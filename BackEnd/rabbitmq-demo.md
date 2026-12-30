# SkillForge RabbitMQ demonstration

## Startup order on this Windows PC

1. Start MySQL (XAMPP). Start RabbitMQ Windows service in Administrator PowerShell:
   `Start-Service RabbitMQ` (use `Restart-Service RabbitMQ` only when a restart is needed).
2. RabbitMQ AMQP is port 5672; management dashboard http://localhost:15672 (local guest/guest).
3. Start Keycloak from Downloads/keycloak-26.8.2/keycloak-26.8.2: `bin\kc.bat start-dev --http-host=127.0.0.1 --http-port=8080` with JDK 21.
4. Run Eureka Server, then MS1–MS5, then API Gateway. Check http://localhost:8761 for registrations.
5. Gateway is port 8086. See keycloak/README.md for the existing realm and public Angular client.

## What the dashboard shows

- Exchange: `skillforge.events` (topic). A routing key directs an event to matching bindings.
- Queues: `skillforge.ms3.formations.v1` receives `formation.published`; MS5 queues `skillforge.ms5.challenges.v1`, `skillforge.ms5.workshops.v1`, and `skillforge.ms5.results.v1` receive `challenge.completed`, `workshop.completed`, and `assessment.validated` respectively.
- Ready = waiting. Unacked = delivered but not acknowledged. Total = ready + unacked. Consumer = listener subscribed to a queue.
- An active consumer normally leaves the ready count at zero: the event is handled and acknowledged.

The temporary `skillforge.demo.trace` queue is bound with `#`, so it receives a copy of each event without consuming a message from a real service queue. It expires after 36 hours unused and keeps at most 100 messages for 24 hours. To recreate it, add a queue in the dashboard (durable, no consumer); add a binding from `skillforge.events` with routing key `#`. Do not purge the application's service queues or other teammates' queues.

Open http://localhost:15672/#/queues/%2F/skillforge.demo.trace and expand Get messages. Use **Nack message requeue true** to inspect a payload without permanently removing it. The `demo.trace` message is synthetic; `formation.published` is the actual service event.

## Repeat a real MS1 -> MS3 publication

For local RabbitMQ demonstration only, MS1 exposes Swagger at http://localhost:8090/swagger-ui.html. The secure external API is the API Gateway (requires a teacher bearer access token); do not expose the direct service port outside localhost.

1. POST /api/v1/formations: `{ "titre": "DEMO RabbitMQ Java", "description": "Demo local", "niveau": "DEBUTANT", "categorie": "Java", "dureeEstimeeHeures": 1 }`. Copy the returned `id`.
2. POST /api/v1/modules: `{ "formationId": "<id>", "titre": "Introduction Java", "ordre": 1 }`. Copy the module ID.
3. POST /api/v1/ressources: `{ "moduleId": "<moduleId>", "type": "LIEN", "titre": "Demo resource", "url": "https://example.com/skillforge-demo", "dureeMinutes": 10 }`.
4. POST /api/v1/formations/{id}/publication. It must return PUBLIEE, version 1. The transactional outbox saves the event in the same database transaction, then the relay publishes it to RabbitMQ.
5. In RabbitMQ, confirm the MS3 queue published/delivered/ack counters increase. The trace queue retains the JSON.

## Verified live example — 30 Dec 2026

Formation: `DEMO RabbitMQ - Java formation 185838`
Formation ID: `8a431233-d60d-4c8c-b2e3-68ada8b992bb`
Event ID: `6916490a-f426-455e-8ffb-b8b1e1a58073`
Routing key: `formation.published`; version: 1.
MS3: published 1, delivered 1, ack 1, ready 0, consumer 1.
Trace: 2 ready messages (synthetic demo and real formation publication).

Presentation explanation: MS1 does not call MS3 to notify it. It publishes the event to a topic exchange, which routes a copy to the MS3 queue. MS3 consumes and stores publication info independently; it acknowledges after handling. If the recipient is offline, the durable queue retains the event for later delivery.
