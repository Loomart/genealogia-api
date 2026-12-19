FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/genealogia-api-0.1.0.jar app.jar

RUN useradd --create-home --uid 10001 app
USER app

ENV PORT=8080
EXPOSE 8080

# El plan gratuito de Render da 512 MB: se limita la memoria de Java a una parte.
CMD ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
