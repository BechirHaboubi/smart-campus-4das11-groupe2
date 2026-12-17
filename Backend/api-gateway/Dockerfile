FROM eclipse-temurin:17
EXPOSE 8090
ADD target/*.jar api-gateway.jar
ENTRYPOINT ["java", "-jar", "api-gateway.jar"]
