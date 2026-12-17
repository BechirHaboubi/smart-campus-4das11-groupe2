FROM eclipse-temurin:17
EXPOSE 8888
ADD target/*.jar configserver.jar
ENTRYPOINT ["java", "-jar", "configserver.jar"]
