FROM maven:3.9.16-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace
COPY pom.xml .
COPY backend backend
RUN mvn -pl backend/config-server -am package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
RUN apk upgrade --no-cache && addgroup -S storesphere && adduser -S storesphere -G storesphere
WORKDIR /app
COPY --from=builder /workspace/backend/config-server/target/*.jar app.jar
COPY infrastructure/config-repo /app/config-repo
USER storesphere
EXPOSE 8888
HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:8888/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
