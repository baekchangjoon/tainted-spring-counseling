# build
FROM gradle:8.10-jdk21 AS build
WORKDIR /app
COPY build.gradle settings.gradle ./
COPY gradle ./gradle
RUN gradle -q dependencies --configuration compileClasspath || true
COPY src ./src
RUN gradle -q -x test bootJar

# run
FROM eclipse-temurin:21-jre
WORKDIR /app
# curl: compose/k8s 헬스체크가 /actuator/health 를 호출하는 데 사용.
# temurin JRE 기본 이미지에는 curl 이 없으므로 명시적으로 설치한다.
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd -r -u 1001 appuser
COPY --from=build /app/build/libs/counseling-service-0.1.0.jar app.jar
USER appuser
EXPOSE 8084
HEALTHCHECK --interval=15s --timeout=5s --retries=20 --start-period=40s \
  CMD curl -fsS http://localhost:8084/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
