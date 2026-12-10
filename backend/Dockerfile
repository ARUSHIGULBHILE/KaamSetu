# Build stage: compile and package the Spring Boot executable jar with JDK 21.
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src src
RUN ./mvnw -B clean package -DskipTests && cp target/kaamsetu-*.jar /app.jar

# Runtime stage: slim JRE 21 image running as a non-root user.
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S kaamsetu && adduser -S kaamsetu -G kaamsetu

COPY --from=builder /app.jar /app/app.jar
RUN chown kaamsetu:kaamsetu /app/app.jar

USER kaamsetu

ENV PORT=8080
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD wget -q -O /dev/null "http://localhost:${PORT:-8080}/api/health" || exit 1

ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=75.0 -jar /app/app.jar"]
