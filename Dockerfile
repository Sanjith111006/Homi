# Multi-stage build (ARCHITECTURE.md §16.4): React build → Spring Boot jar → small JRE image.

FROM node:24-alpine AS frontend
WORKDIR /build/frontend
# Public, build-time values only (API.md §13.2). Never pass a secret as a build argument.
ARG VITE_FIREBASE_API_KEY=""
ARG VITE_FIREBASE_PROJECT_ID=""
ARG VITE_FIREBASE_MESSAGING_SENDER_ID=""
ARG VITE_FIREBASE_APP_ID=""
ARG VITE_FIREBASE_VAPID_KEY=""
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /build/backend
COPY backend/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
COPY --from=frontend /build/frontend/dist ./src/main/resources/static
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S homi && adduser -S -G homi homi
WORKDIR /app
COPY --from=backend /build/backend/target/homi-backend-*.jar /app/homi.jar
USER homi
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/homi.jar"]
