# syntax=docker/dockerfile:1
# GWENA API image. Build context: repository root (the API needs the whole Maven reactor).
#   docker build -f apps/api/Dockerfile -t gwena-api .

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY packages packages
COPY apps/api apps/api
# Tests run in CI (./mvnw verify, with Testcontainers); the image build only packages.
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q -pl apps/api -am package -DskipTests \
 && cp apps/api/target/gwena-api-*.jar /app.jar

FROM eclipse-temurin:21-jre
# curl is only for the container health check.
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --uid 10001 --no-create-home gwena
COPY --from=build /app.jar /opt/gwena/app.jar
USER 10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=6 \
  CMD curl -fsS http://localhost:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-jar", "/opt/gwena/app.jar"]
