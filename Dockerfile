# ---------- Build stage ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src

# Cache dependencies first
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -q -B -DskipTests dependency:go-offline

# Compile & package the Spring Boot fat JAR
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -q -B clean package -DskipTests

# ---------- Runtime stage ----------
FROM eclipse-temurin:21-jre
RUN useradd -u 10001 -r -s /usr/sbin/nologin app
WORKDIR /app
COPY --from=build /src/target/*.jar /app/com.cybergrid.assignment.jar

USER app
ENTRYPOINT ["java","-jar","com.cybergrid.assignment.jar"]
