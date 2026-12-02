FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
RUN apk add --no-cache maven
COPY pom.xml ./
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S datamesh && adduser -S datamesh -G datamesh
COPY --from=build /workspace/target/*.jar app.jar
USER datamesh
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
