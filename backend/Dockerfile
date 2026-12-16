# ==============================================================================
# IdeaBridge Backend — Production Multi-Stage Dockerfile (Java 21 + Spring Boot)
# Build context: backend/
# ==============================================================================

FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Copy Maven Wrapper and POM first to leverage Docker layer caching
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw dependency:go-offline -B

# Copy application source (including static frontend assets) and build JAR
COPY src/ src/
RUN ./mvnw clean package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Run as a non-root user for production container security
RUN addgroup -S ideabridge && adduser -S ideabridge -G ideabridge
COPY --from=build --chown=ideabridge:ideabridge /app/target/ideabridge-backend-*.jar app.jar
USER ideabridge

ENV PORT=8080
# Tuned for 512 MB Railway Free containers (keeps heap + off-heap safely under 0.5 GB)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=45.0 -XX:InitialRAMPercentage=25.0 -XX:+UseSerialGC -XX:MaxMetaspaceSize=128m -Xss512k -Djava.security.egd=file:/dev/./urandom"
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://127.0.0.1:${PORT}/api/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
