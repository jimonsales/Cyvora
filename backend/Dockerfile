FROM eclipse-temurin:21-jdk AS build

WORKDIR /workspace
COPY android/gradlew ./gradlew
COPY android/gradle ./gradle
COPY backend ./backend
RUN chmod +x ./gradlew \
    && ./gradlew --no-daemon -p backend installDist

FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=build --chown=10001:10001 \
    /workspace/backend/build/install/cyvora-backend/ /app/
USER 10001
EXPOSE 10000
ENTRYPOINT ["/app/bin/cyvora-backend"]
