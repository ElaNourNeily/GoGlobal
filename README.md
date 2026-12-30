# SkillForge

SkillForge is an educational platform for training, competitions, workshops, assessments, portfolios and certifications. This repository contains the Spring Boot microservices, API Gateway, Eureka discovery server, Angular frontend and the Keycloak realm template / login theme.

## Local development

- JDK 21, Maven, Node.js and npm.
- MySQL (3306), RabbitMQ (5672, optional management UI 15672).
- Keycloak 26.8.2 (8080), Eureka (8761), Gateway (8086).
- MS1 catalogue (8090), MS2 competitions (8082), MS3 workshops (8083), MS4 evaluations (8084), MS5 certifications (8085). MS6 assistance and feedback (8087, Laravel and MongoDB).
- Angular: from FrontEnd, run npm ci then npm start (4200).

See [backend startup instructions](BackEnd/README.md), [Keycloak setup](BackEnd/keycloak/README.md), [frontend README](FrontEnd/README.md) [MS6 Laravel setup](BackEnd/ms6/README.md) and [RabbitMQ demo](BackEnd/rabbitmq-demo.md).

The Keycloak distribution and existing local identity database are deliberately not tracked. For a new installation, download the matching official distribution, configure a local database, import the realm template and copy the custom theme as described in the Keycloak guide. Create your own local accounts and credentials; do not commit them.

The project is currently a local development demonstration. Do not expose the microservice ports directly to the public Internet.
