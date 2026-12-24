FROM maven:3.9.16-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace
COPY pom.xml .
COPY backend backend
RUN mvn -pl backend/warehouse-management-service -am package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
RUN apk upgrade --no-cache && addgroup -S storesphere && adduser -S storesphere -G storesphere
WORKDIR /app
COPY --from=builder /workspace/backend/warehouse-management-service/target/*.jar app.jar
USER storesphere
EXPOSE 8087
HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=3 CMD wget -qO- http://localhost:8087/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
