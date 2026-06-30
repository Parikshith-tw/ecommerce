FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app

# Highlight: Changed from 'target/*.jar' to Gradle's 'build/libs/*.jar'
COPY build/libs/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]