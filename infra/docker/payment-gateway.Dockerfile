# 빌드 기준 폴더는 저장소의 루트다.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY apps/external/payment-gateway .
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home gateway
WORKDIR /app
COPY --from=build /src/build/libs/*.jar payment-gateway.jar
USER gateway
ENTRYPOINT ["java", "-jar", "payment-gateway.jar"]
