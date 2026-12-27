# syntax=docker/dockerfile:1
# ---------- MedicalRecord Service (port 8087) ----------
# Etape 1 : compiler le .jar avec Maven dans un conteneur (pas besoin de lancer mvn install sur le PC).
# Le cache /root/.m2 est partage entre les services : les dependances ne sont telechargees qu'une fois.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -q dependency:go-offline -DskipTests || true
COPY src ./src
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -q -DskipTests package && cp target/*.jar app.jar

# Etape 2 : image d'execution legere avec Java 17 (comme dans l'atelier : eclipse-temurin).
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/app.jar app.jar
EXPOSE 8087
ENTRYPOINT ["java", "-jar", "app.jar"]
