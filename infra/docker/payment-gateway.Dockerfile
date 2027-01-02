# 빌드 기준 폴더는 저장소의 루트다.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY apps/external/payment-gateway .
# 동시에 빌드하는 스토어와 캐시를 함께 쓰면 잠금을 기다리다 실패한다.
RUN --mount=type=cache,id=gradle-payment-gateway,target=/root/.gradle ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home gateway
WORKDIR /app
COPY --from=build /src/build/libs/*.jar payment-gateway.jar
USER gateway
ENTRYPOINT ["java", "-jar", "payment-gateway.jar"]
