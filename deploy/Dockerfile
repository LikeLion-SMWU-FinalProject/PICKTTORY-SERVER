FROM eclipse-temurin:21-jre-alpine
COPY --chmod=0444 app.jar /app.jar
USER 10001:10001
ENTRYPOINT ["java", "-Xmx512m", "-jar", "/app.jar"]
