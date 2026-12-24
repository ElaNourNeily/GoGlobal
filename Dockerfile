# =====================================================================================
# MS1 Catalogue : image Docker (cours Docker, Atelier 1)
#   docker build -t ms-catalogue:v1.0 .
# Build en 2 étapes : Maven compile et produit le .jar, l'image finale ne contient que Java + le jar.
# =====================================================================================

# ---- étape 1 : construire le .jar avec Maven ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

# ---- étape 2 : image d'exécution (légère, utilisateur non root) ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && useradd --system --create-home skillforge
COPY --from=build /app/target/ms-catalogue.jar app.jar
USER skillforge
EXPOSE 8090
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
# /actuator/health est ouvert sans jeton (cours Chapitre 4 : Actuator)
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD curl -fs http://localhost:8090/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
