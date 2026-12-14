# Etapa 1: Build da aplicação Spring Boot (Java 21)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

# Baixa dependências primeiro para aproveitar o cache de camadas do Docker
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

# Etapa 2: Runtime enxuto com JRE 21 e usuário não-root
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S app && adduser -S app -G app

COPY --from=build /app/target/*.jar /app/app.jar
RUN chown app:app /app/app.jar

USER app

EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

HEALTHCHECK --interval=15s --timeout=5s --start-period=35s --retries=5 \
  CMD wget -qO- http://localhost:8080/api/status >/dev/null 2>&1 || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
