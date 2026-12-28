# Imagen de la API de Cuentas Claras para la nube (compilación y ejecución en dos etapas)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# El perfil prod exige DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET y CORS_ORIGIN (sin valores por defecto)
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
USER 1000
ENTRYPOINT ["java", "-jar", "app.jar"]
