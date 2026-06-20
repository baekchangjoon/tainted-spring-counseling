# KNOWN-LIMITATIONS — counseling (Method 1, graph-rag)

이 문서는 **도구 한계(tool limitation)** 로 자동 생성되지 못한 커버리지와, (해당 시) 격리한
테스트를 정직하게 고지한다. 생성된 테스트는 절대 약화(weaken)하지 않았다.

## 1. (하드 블로커) WebFlux **함수형 라우팅**(`RouterFunction`) REST endpoint는 탐색되지 않음

### 증상
도구 1(`graph-rag-builder`) 의 정적 분석 결과 **REST endpoint 0개**가 캡처됐다
(`graph.json`: `"endpoints": []`, `"paths": []`, `"httpCalls": []`). 반면 Kafka consumer
2개(`post.created`, `graph.updated`)는 정상 캡처됐다.

```
graph saved: 0 endpoints, 0 paths, 0 sql, 0 http, 0 tables, 0 mappers
exploration coverage [counseling]: line 41/211 (19%), branch 2/10 (20%)
coveredAppClasses: [com.tainted.counseling.kafka.CounselingKafkaConsumer]
```

### 근본 원인 (captured-vs-replayed 가 아니라 **discovery 한계**)
counseling 의 2개 REST endpoint 는 **WebFlux 함수형 라우팅**으로 정의돼 있다:

```java
// com.tainted.counseling.web.CounselingRouter
RouterFunctions.route()
    .POST("/internal/counseling/sessions", handler::createSession)
    .POST("/internal/counseling/sessions/{id}/messages", handler::sendMessage)
    .build();
```

도구 1 의 endpoint 탐지기 `io.graphrag.builder.index.EndpointIndexer` 는 **Spoon 정적 분석으로
애너테이션 기반 Spring MVC 컨트롤러만** 인식한다 — `@RestController` + `@RequestMapping` /
`@GetMapping` / `@PostMapping` / `@PutMapping` / `@DeleteMapping` / `@PatchMapping`.
`RouterFunction`(`RouterFunctions.route().POST(...).build()`) 으로 등록된 함수형 라우트는
**전혀 인식하지 못한다**(코드 전수 확인: 빌더·제너레이터 어디에도 `RouterFunction` 처리 없음).

먼저 캡처된 endpoint 가 없으면 동적 탐색기 `explore()` 가 해당 HTTP 경로를 한 번도 때리지 않아,
요청/응답/상태코드/SQL 캡처가 전부 비게 된다 → REST 테스트가 합성될 입력 자체가 없다.

이는 **SUT 설정 문제가 아니다.** SUT 는 Java 21 로 정상 부팅했다(`sut.log`:
`Netty started on port ...`, `Started CounselingApplication in 6.674 seconds`). DB-less +
Redis + Kafka 배선도 모두 정상 동작했다. 순수하게 **함수형 라우팅 미지원이라는 도구 한계**다.

이 모노레포에서 Method 1 이 성공한 6개 sibling(mindgraph·notification·analytics·auth-user·
community·diary)은 **모두 애너테이션 기반 `@RestController`** 를 쓴다. counseling 만 유일하게
함수형 라우팅을 쓰므로 이 한계에 처음 부딪혔다.

### 영향받는 endpoint (자동 커버 불가)
| endpoint | 다운스트림 동기 호출 | 비고 |
|---|---|---|
| `POST /internal/counseling/sessions` | 없음 (Redis save 만) | EASY 였을 것 — discovery 만 됐다면 |
| `POST /internal/counseling/sessions/{id}/messages` | `mindGraphClient.graphContextFor()` (fault-tolerant: catch→`""`) + `counselorClient.reply()` (네트워크 없는 결정론적 mock) | session 선행 POST 필요한 상태 결합 |

### 왜 우회(`--manual-paths`)를 쓰지 않았나
`--manual-paths <dir>` 는 **이미 탐색된 `ExploredPath` JSON** 을 `paths` 에 병합할 뿐이다
(`BuilderCli.mergeManualPaths`). 이를 쓰려면 캡처된 요청·응답·상태코드·SQL 을 **사람이 통째로
손으로 날조**해야 하고, 그래도 제너레이터가 합성하려면 대응하는 `endpoints[]` 항목이 필요하다.
이는 "도구가 실제로 라이브 SUT 를 때려 결정론적으로 캡처·합성한다"는 Method 1 의 본질을 깨고
**테스트를 손으로 지어내는 것(=fabrication/weakening)** 이 된다. 따라서 채택하지 않았다.

### 정직한 결론
- 함수형 REST 2개는 **자동 생성 불가** — 이 모노레포 기준 **블랙박스 Method 1 으로 커버 안 됨**.
- 단, Kafka consumer 2개는 정상 캡처돼 **GREEN 테스트로 생성**됐다(아래 README 참고).
- 근본 해결책은 SUT 변경이 아니라 **빌더 `EndpointIndexer` 에 `RouterFunction` 탐지 추가**다
  (별도 도구 개선 항목 — 이 아카이브 범위 밖).

## 2. Quarantine: 없음

문서화된 생성기 결정성 실패(요청별 UUID/timestamp·flaky captured-status·empty-path-var
404-vs-400·stale-seed captured-vs-replayed·unreachable downstream)는 **발생하지 않았다.**
생성된 Kafka consumer 테스트 2개가 모두 결정적으로 GREEN 이므로 격리한 테스트가 없다.
`quarantine/` 디렉터리는 비어 있다(없음).

## 3. 커버리지 정직 고지 (Kafka 경로)

생성된 2개 테스트는 consumer 가 **이벤트를 예외 없이 처리하는지(side-effect smoke)** 만 단언한다
(`graph.json` 의 capturedSqlIds 가 비어 있어 SQL/Redis 단언 없음). 구체적으로:

- `kafka-post-created` → `handlePostCreated` 는 `communityClient.addAiComment()`(`.block()`,
  **fault-tolerant 아님**)를 부르므로 community 가 없으면 listener 스레드에서 예외가 난다. 하지만
  테스트는 **publish 가 테스트 측에서 예외 없이 완료되는지**만 본다(consumer 예외는 비동기).
  → "AI 댓글이 community 에 실제 등록됐다" 같은 상태 결합 단언은 이 자동 경로로 커버 안 됨.
- `kafka-graph-updated` → `handleGraphUpdated` 는 mindgraph 재조회(fault-tolerant)만 하고
  현재 구현은 Redis write 가 없다 → smoke 만으로 충분.

`POST .../messages` 의 happy-path(session 선행 생성 후 메시지 전송 → 200 + reply)는
**상태 결합 시나리오**라 자동 생성 한계에 해당한다(quarantine 아님). 위 1번의 discovery
한계 때문에 어차피 REST 경로 자체가 탐색되지 않았다.
