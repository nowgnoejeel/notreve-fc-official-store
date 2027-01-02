FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY . .
# 동시에 빌드하는 결제 서버와 캐시를 함께 쓰면 잠금을 기다리다 실패한다.
RUN --mount=type=cache,id=gradle-store,target=/root/.gradle ./gradlew --no-daemon :apps:api:bootJar

FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home store \
    # 새 볼륨은 이 폴더의 소유자를 물려받는다.
    && mkdir -p /data/images && chown store /data/images
WORKDIR /app
COPY --from=build /src/apps/api/build/libs/*.jar store.jar
USER store
ENTRYPOINT ["java", "-jar", "store.jar"]
