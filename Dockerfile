# Stage 1: Build the JAR using Maven and Java 25
FROM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /app

COPY libs ./libs
RUN mvn install:install-file -Dfile=libs/security-starter-0.0.1-SNAPSHOT.jar -DpomFile=libs/security-starter-0.0.1-SNAPSHOT.pom && \
    mvn install:install-file -Dfile=libs/PaymentKit-0.0.1-SNAPSHOT.jar -DpomFile=libs/PaymentKit-0.0.1-SNAPSHOT.pom

COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Run the JAR on a slim Java 25 JRE
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]
