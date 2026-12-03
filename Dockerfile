# Imagen de ms_torneos_security. Se construye en dos etapas: la primera compila con Maven y la segunda
# solo lleva Java y el .jar, así la imagen final no carga con Maven ni con el código fuente.
# La configuración (base de datos, claves, URLs) llega por variables de entorno desde docker-compose.yml.

# Etapa 1: compilar
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Primero solo el pom: mientras no cambie, Docker reutiliza las dependencias ya descargadas.
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
# Las pruebas necesitan una base de datos, por eso no se corren al construir la imagen.
RUN mvn -B -ntp package -DskipTests

# Etapa 2: correr
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8181
ENTRYPOINT ["java", "-jar", "app.jar"]
