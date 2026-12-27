# HRM API (Spring Boot, Java 21).
#
# Build, from this folder:
#   docker build -t hrm-api .
#
# On the VPS, run it with docker-compose.yml in this folder (memory limit and heap sizes).
# Without compose: settings and secrets come from an env file kept outside the image (see .env.example);
# the port is published on the host's loopback only, and uploaded documents live in a volume:
#   docker run -d --name hrm-api --env-file /etc/hrm/hrm-api.env \
#     -p 127.0.0.1:5055:5055 -v hrm-documents:/var/lib/hrm/documents hrm-api

# ---- Build: compile and package the jar ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Dependencies first, so this layer is reused until pom.xml changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Tests belong to CI (`mvn test`); the image build only packages.
# The jar is then split into layers so a code change does not re-ship every dependency.
RUN mvn -B -q package -DskipTests \
 && cp target/hrm-api-*.jar app.jar \
 && java -Djarmode=tools -jar app.jar extract --layers --destination extracted

# ---- Runtime: JRE only, non-root ----
FROM eclipse-temurin:21-jre

RUN groupadd --system --gid 10001 hrm \
 && useradd --system --uid 10001 --gid hrm --home-dir /app --shell /usr/sbin/nologin hrm \
 && mkdir -p /app /var/lib/hrm/documents \
 && chown hrm:hrm /var/lib/hrm/documents

WORKDIR /app
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./

# The application defaults to 127.0.0.1, which nothing outside the container could reach.
# Inside the container it listens on every interface; what the host exposes is decided by the
# publish mapping (`-p 127.0.0.1:5055:5055`). With `--network host`, set HRM_BIND_ADDRESS=127.0.0.1.
# JAVA_TOOL_OPTIONS holds heap sizing only; docker-compose.yml replaces it with fixed sizes.
ENV HRM_BIND_ADDRESS=0.0.0.0 \
    HRM_PORT=5055 \
    HRM_DOCUMENTS_ROOT=/var/lib/hrm/documents \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=50"

USER 10001:10001
EXPOSE 5055
VOLUME ["/var/lib/hrm/documents"]

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
  CMD curl -fsS "http://127.0.0.1:${HRM_PORT}/actuator/health/readiness" > /dev/null || exit 1

# Exec form: the JVM is PID 1 and receives SIGTERM, so `server.shutdown: graceful` applies.
# An OutOfMemoryError stops the JVM so Docker restarts it, whatever JAVA_TOOL_OPTIONS says.
ENTRYPOINT ["java", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
