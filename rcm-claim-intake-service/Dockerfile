# Build with: docker build -f rcm-claim-intake-service/Dockerfile -t rcm-claim-intake-service .
# (context must be the repo root so the Maven reactor can resolve rcm-common)
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY rcm-common/pom.xml rcm-common/pom.xml
COPY rcm-claim-intake-service/pom.xml rcm-claim-intake-service/pom.xml
COPY rcm-edi837-service/pom.xml rcm-edi837-service/pom.xml
COPY rcm-config-server/pom.xml rcm-config-server/pom.xml
COPY rcm-discovery-server/pom.xml rcm-discovery-server/pom.xml
COPY rcm-api-gateway/pom.xml rcm-api-gateway/pom.xml
RUN mvn -q -pl rcm-claim-intake-service -am dependency:go-offline

COPY rcm-common/src rcm-common/src
COPY rcm-claim-intake-service/src rcm-claim-intake-service/src
RUN mvn -q -pl rcm-claim-intake-service -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /workspace/rcm-claim-intake-service/target/rcm-claim-intake-service.jar app.jar
USER app
EXPOSE 9081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
