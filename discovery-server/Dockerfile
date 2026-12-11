FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/*.jar app.jar

RUN groupadd --system appgroup && \
    useradd --system --gid appgroup appuser

USER appuser

EXPOSE 8761

ENTRYPOINT ["java", "-jar", "app.jar"]