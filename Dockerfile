# syntax=docker/dockerfile:1.7

# ---- Stage 1: build -------------------------------------------------------------------
# Runs on the build machine/runner; the JDK and Maven never reach the final image.
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /workspace

# Dependencies first, in their own layer: they are re-downloaded only when pom.xml changes.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

# ---- Stage 2: runtime -----------------------------------------------------------------
# JRE only (~190 MB) instead of the full JDK image, and a non-root user: smaller image and a
# container that cannot write to its own binaries.
FROM eclipse-temurin:17-jre-alpine AS runtime

# wget is used by the HEALTHCHECK; tzdata keeps log timestamps readable.
RUN apk add --no-cache wget tzdata \
    && addgroup -S app && adduser -S -G app app

WORKDIR /app
COPY --from=build --chown=app:app /workspace/target/hotel-management-*.jar app.jar

USER app
EXPOSE 8080

# Container-friendly JVM flags: respect the container memory limit, use it sensibly for heap.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseContainerSupport -XX:+ExitOnOutOfMemoryError" \
    SPRING_PROFILES_ACTIVE=prod

HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
