FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/ms-rutaexpress-kafka-admin-0.0.1-SNAPSHOT.jar app.jar
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8091
ENTRYPOINT ["java", "-jar", "app.jar"]
