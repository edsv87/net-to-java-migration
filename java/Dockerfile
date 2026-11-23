# Build context: this directory (docker build -t aitoolkit-api java)
# Configuration comes only from environment variables (see migration/04-architecture/infrastructure.md, section 4).

FROM eclipse-temurin:21.0.13.1_2-jdk AS build
WORKDIR /build
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src/ src/
# The quality gates (format, tests, coverage, CRAP) run in CI with `verify`; this step only packages.
RUN ./mvnw -B -q -DskipTests package

FROM eclipse-temurin:21.0.13.1_2-jre-alpine
RUN addgroup -S app && adduser -S -G app app
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
USER app
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/health >/dev/null || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
