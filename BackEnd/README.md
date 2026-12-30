# SkillForge local integration

The gateway now requires Keycloak access tokens (see [Keycloak setup](keycloak/README.md)). The backend services remain local-only; do not expose their direct ports.
Start RabbitMQ on port 5672, then Eureka on 8761, the services below, and finally the
API Gateway on 8086. Open each module by its own pom.xml in IntelliJ. JDK 21 can
run all these modules.

| Module | API port | Database |
|---|---:|---|
| ms1 | 8090 | MySQL catalogue_db |
| ms2/ms-competitions | 8082 | MySQL competitions_db |
| ms3 | 8083 | Persistent H2 in the MS3 module |
| ms4 | 8084 | MySQL evaluations_db |
| ms5/ms5-certifications | 8085 | MySQL certifications_db |

MS1, MS2, MS4 and MS5 default to MySQL port 3306. Configure the database user and
password in the module's IntelliJ run configuration when they differ from your local
installation. MS1 uses DB_USER; MS2, MS4 and MS5 use DB_USERNAME. The smoke test uses H2
overrides, which keep it independent of existing project data.

The Gateway serves /api/v1 routes. Internal /internal/v1 routes remain direct
service-to-service endpoints. For MS5 portfolio and certificate operations through the gateway the X-User-Id is derived from the JWT subject. Use the same UUID when answering an
evaluation if you want MS5 to verify it for that portfolio.

RabbitMQ uses the shared topic exchange skillforge.events. MS3 consumes
formation.published and publishes workshop.completed. MS5 consumes
assessment.validated from MS4, and verifies results synchronously through Eureka.
MS2 checks referenced evaluations through Eureka and MS4 when publishing a challenge.
Competitions without an evaluation reference can still publish. When MS2 validates
a participant's score, it queues ChallengeCompleted v1 in the same database transaction.
MS5 consumes challenge.completed through skillforge.ms5.challenges.v1 and stores the
participant and final score once per eventId. This receipt does not issue a certificate.

MS5 also consumes workshop.completed in its own queue, skillforge.ms5.workshops.v1.
It stores the workshop and IDs of present students once per eventId. This receipt
does not issue a certificate. MS6 is implemented in Laravel (port 8087). See [MS6 startup and integrations](ms6/README.md).

