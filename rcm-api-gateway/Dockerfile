# Build with: docker build -f rcm-api-gateway/Dockerfile -t rcm-api-gateway .
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY rcm-common/pom.xml rcm-common/pom.xml
COPY rcm-claim-intake-service/pom.xml rcm-claim-intake-service/pom.xml
COPY rcm-edi837-service/pom.xml rcm-edi837-service/pom.xml
COPY rcm-config-server/pom.xml rcm-config-server/pom.xml
COPY rcm-discovery-server/pom.xml rcm-discovery-server/pom.xml
COPY rcm-api-gateway/pom.xml rcm-api-gateway/pom.xml
RUN mvn -q -pl rcm-api-gateway dependency:go-offline

COPY rcm-api-gateway/src rcm-api-gateway/src
RUN mvn -q -pl rcm-api-gateway package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /workspace/rcm-api-gateway/target/rcm-api-gateway.jar app.jar
USER app
EXPOSE 9080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
