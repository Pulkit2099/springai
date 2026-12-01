# --- Spring Boot backend (Render / Docker) -----------------------------------
# Build context is the REPO ROOT (see render.yaml), so paths are relative to
# springai/, not springai/backend/.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml .
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

# Non-root user - Render (and Docker best practice) prefer it
RUN useradd -r -u 1001 appuser
USER appuser

COPY --from=build /app/target/*.jar app.jar

# Persona images are written here at runtime (seeded from the classpath on
# first boot). Mount a volume if you want uploads to survive a redeploy.
ENV PERSONA_DIR=/app/persona
ENV PROFILE_FILE=/app/data/profile.json
RUN mkdir -p /app/persona /app/data

EXPOSE 8080

# Render performs the health check itself via healthCheckPath in render.yaml,
# so no in-container HEALTHCHECK (the slim JRE image ships neither curl nor wget).

ENTRYPOINT ["java", "-jar", "app.jar"]
