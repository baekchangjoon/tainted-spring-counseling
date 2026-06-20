# graphrag-blackbox (counseling · Method 1)

graph-rag 테스트 생성기(**Method 1** = 도구 1 `graph-rag-builder` 로 코드 사실을 그래프로
캡처 → 도구 2 `test-generator` 로 RestAssured/Kafka 테스트를 **결정적**으로 합성)로 counseling
서비스에 대해 생성한 **out-of-process 블랙박스 테스트** 자산이다. LLM 없음, 같은 입력 → 같은 결과.

자기 완결형(self-contained) 아카이브다 — 생성 소스, 그래프 사실(`graph.json`), 탐색 리포트,
도구 2 요청 스펙, 그리고 도구 한계 고지(`KNOWN-LIMITATIONS.md`)를 모두 담는다.

## 결과 요약

- **counseling 프로파일:** WebFlux(reactive) · **Redis**(ReactiveRedisTemplate, 관계형 DB 없음 →
  **DB-less**) · **Kafka consumer**(`post.created`·`graph.updated`) · community/mindgraph 로의
  inter-service WebClient.
- **캡처된 endpoint:** Kafka consumer **2개** (`kafka-post-created`, `kafka-graph-updated`).
- **REST endpoint: 0개 캡처** — counseling 은 이 모노레포에서 **유일하게 WebFlux 함수형
  라우팅(`RouterFunction`)** 을 쓰는데, 도구 1 의 `EndpointIndexer` 는 **애너테이션 기반
  `@RestController` 만** 인식한다 → 함수형 REST 2개(`POST /internal/counseling/sessions`,
  `POST /internal/counseling/sessions/{id}/messages`)는 **탐색되지 않음**. 상세·근본 원인·왜
  `--manual-paths` 우회를 안 썼는지는 **`KNOWN-LIMITATIONS.md` 1번** 참고.
- **생성 테스트:** 2 (Kafka consumer 2). **GREEN: 2 / 2, quarantine: 0, fail: 0.**
- **outbound HTTP(탐색 경로):** REST 경로가 탐색되지 않아 캡처 0. (참고: `sendMessage` REST 는
  mindgraph 를 동기 호출하나 **fault-tolerant**(catch→`""`)라 다운스트림 없이도 정상 동작했을
  것이고, community 호출은 **Kafka 경로 전용**이다 → 어차피 WireMock `--external-stubs` **불필요**.)
- **DB-less:** `--db-service postgres`(더미) + 더미 `JDBC_URL` 로 처리. SUT 는 클래스패스에
  JDBC/JPA 가 없어 throwaway postgres 컨테이너에 연결하지 않아 무해. **Redis + Kafka 만으로 부팅.**

## 디렉터리

```
graphrag-blackbox/
├── README.md                       # 이 문서
├── KNOWN-LIMITATIONS.md            # 함수형 라우팅 미탐색(하드 한계) + quarantine 없음 고지
├── generated-tests/                # 도구 2 산출 (GREEN 2건, 하니스로 그대로 복사해 실행)
│   ├── io/graphrag/generated/counseling/
│   │   ├── PostCreatedConsumerTest_X1.java    # kafka_post_created_x1
│   │   └── GraphUpdatedConsumerTest_X1.java   # kafka_graph_updated_x1
│   └── generation-result.json
├── graph/
│   ├── graph.json                  # 도구 1 캡처 사실(Kafka consumer 2 + 빈 endpoints/paths/sql/http)
│   └── exploration-report.json     # 분기 커버리지(app branch 2/10, CounselingKafkaConsumer)
└── requests/                       # 도구 2 입력 요청 스펙(Kafka consumer 2)
    ├── request-kafka-post-created.json
    └── request-kafka-graph-updated.json
```
(quarantine 없음 → `quarantine/` 디렉터리 없음.)

## 정확한 재현 절차 (exact reproduce)

전제: Docker 데몬, **JDK 21**(SUT 빌드·구동용), Corretto 17(graph-rag 빌드용), graph-rag 레포 빌드됨.

```bash
# 경로 변수
CNS=/Users/changjoonbaek/github_tainted-spring/tainted-spring-counseling
GR=/Users/changjoonbaek/github_graph-rag-test-generator/graph-rag
PLAT=/Users/changjoonbaek/github_tainted-spring/tainted-spring-platform
J17=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home
J21=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/jdk-21.0.11+10/Contents/Home
W=$GR/.work/counseling

# 0) SUT boot jar 빌드 — JDK 21 필수 (build.gradle: JavaLanguageVersion.of(21), Spring Boot 3.4.1).
#    산출물: build/libs/counseling-service-0.1.0.jar
( cd $CNS && JAVA_HOME=$J21 ./gradlew bootJar -x test )

# 1) 도구 1 — graph-rag-builder (분석 모드). graph-rag gradlew 는 corretto-17 로 돌리되,
#    SUT 프로세스는 jar 가 Java 21 로 빌드됐으므로 --sut-java-home 에 JDK 21 을 준다.
#    DB-less: --db-service postgres(더미) + --with-redis --with-kafka.
cd $GR
export JAVA_HOME=$J17
rm -rf "$W" && mkdir -p "$W"
./gradlew :graph-rag-builder:run --args="build \
  --sut-src       $CNS/src/main/java \
  --sut-resources $CNS/src/main/resources \
  --sut-jar       $CNS/build/libs/counseling-service-0.1.0.jar \
  --sut-compose   $PLAT/docker-compose.yml \
  --sut-id counseling --db-service postgres --with-redis --with-kafka \
  --sut-java-home $J21 \
  --out $W/graph-out"
# 기대: 'graph saved: 0 endpoints, ... 0 http' + Kafka consumer 2개 캡처.
#       (REST 0 = 함수형 라우팅 미탐색, KNOWN-LIMITATIONS.md 1번)

# 2) 도구 2 — test-generator: Kafka consumer 2개 합성 (authMode DISABLED).
mkdir -p "$W/requests" "$W/generated"
cp requests/request-kafka-post-created.json  "$W/requests/"   # 이 아카이브의 requests/ 사용
cp requests/request-kafka-graph-updated.json "$W/requests/"
for r in kafka-post-created kafka-graph-updated; do
  ./gradlew -q :test-generator:run --args="generate \
    --request $W/requests/request-$r.json --graph $W/graph-out --out $W/generated"
done

# 3) compose 로 counseling 기동 (redis+kafka 동반). host port 8084, kafka host 9092.
docker compose -p grcounseling -f $PLAT/docker-compose.yml up -d --build counseling
until curl -fsS http://localhost:8084/actuator/health | grep -q '"status":"UP"'; do sleep 3; done

# 4) :e2e:test 하니스로 실행 — DB-less: 더미 JDBC_URL + KAFKA_BOOTSTRAP.
#    가장 간단: 이 아카이브의 generated-tests/io 를 그대로 복사.
cp -R generated-tests/io $GR/e2e/build/generated-tests/
APP_BASE_URI=http://localhost:8084 \
JDBC_URL=jdbc:none://dbless-counseling \
KAFKA_BOOTSTRAP_SERVERS=localhost:9092 \
  ./gradlew :e2e:test --rerun
# 기대: BUILD SUCCESSFUL, 2 tests, 0 failures, 0 errors, 0 skipped
```

## 정리 (cleanup)

```bash
GR=/Users/changjoonbaek/github_graph-rag-test-generator/graph-rag
PLAT=/Users/changjoonbaek/github_tainted-spring/tainted-spring-platform
# 하니스에 복사한 생성 테스트 제거
rm -rf $GR/e2e/build/generated-tests/io
# (이 서비스는 junit-platform.properties 미생성 — 복사/삭제 불필요)
# compose 스택 down + 볼륨 삭제
docker compose -p grcounseling -f $PLAT/docker-compose.yml down -v
```

## Gotchas (실측)

- **함수형 라우팅 미탐색(핵심):** REST endpoint 가 `RouterFunction` 으로 등록되면 도구 1 이
  못 잡는다 → REST 테스트 0. `KNOWN-LIMITATIONS.md` 1번 필독. 6개 sibling 은 모두
  `@RestController` 라 이 문제가 없었다.
- **JDK 21 필수:** counseling 은 `JavaLanguageVersion.of(21)` + Spring Boot 3.4.1, 런타임
  이미지 `eclipse-temurin:21-jre`. SUT jar 는 Java 21 로 빌드·구동해야 한다
  (`--sut-java-home $J21`). graph-rag 자체 빌드는 corretto-17 로 했다.
- **SUT jar 이름:** `counseling-service-0.1.0.jar` (Dockerfile `COPY` + build.gradle version).
- **DB-less:** 클래스패스에 JDBC/JPA 없음 → 더미 postgres 컨테이너 무해. 런 하니스 `TestScope`
  가 `JDBC_URL` 존재만 강제하므로 더미 `jdbc:none://dbless-counseling` 를 넘긴다(실제 연결 없음).
- **Redis:** db **2** (`spring.data.redis.database: 2`), 세션 키 `counseling:session:{id}`,
  TTL 24h. Kafka consumer 가 직접 Redis 를 쓰진 않아 capturedSql 은 비어 있다.
- **host port:** counseling `8084:8084`, kafka `9092:9092` (PLAINTEXT_HOST 리스너).
- **outbound HTTP 스텁 불필요:** `sendMessage` 의 mindgraph 호출은 fault-tolerant(catch→`""`),
  community 호출은 Kafka 경로 전용 → 다운스트림 없이도 안전 → `--external-stubs` 안 씀.

생성 환경: SUT=JDK 21(jdk-21.0.11), graph-rag=corretto-17.0.18, Docker. authMode=DISABLED.
