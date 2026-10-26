# Build with: docker build -f rcm-discovery-server/Dockerfile -t rcm-discovery-server .
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY rcm-common/pom.xml rcm-common/pom.xml
COPY rcm-claim-intake-service/pom.xml rcm-claim-intake-service/pom.xml
COPY rcm-edi837-service/pom.xml rcm-edi837-service/pom.xml
COPY rcm-config-server/pom.xml rcm-config-server/pom.xml
COPY rcm-discovery-server/pom.xml rcm-discovery-server/pom.xml
COPY rcm-api-gateway/pom.xml rcm-api-gateway/pom.xml
RUN mvn -q -pl rcm-discovery-server dependency:go-offline

COPY rcm-discovery-server/src rcm-discovery-server/src
RUN mvn -q -pl rcm-discovery-server package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /workspace/rcm-discovery-server/target/rcm-discovery-server.jar app.jar
USER app
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
