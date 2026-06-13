# counseling-service — AI 상담사 4페르소나 1:1 챗 마이크로서비스

> [tainted-spring MSA 테스트베드](https://github.com/baekchangjoon/tainted-spring-msa) 의 일부입니다.

---

## 역할

- **4명의 AI 상담사 페르소나** (공감형 수현 · 분석형 성우 · 진심형 진수 · 희망형 다혜) 와 사용자가 1:1 챗 세션을 진행합니다.
- **결정론적 LLM mock**: 같은 입력에는 항상 같은 답을 반환하여 테스트 재현성을 보장합니다.
- **mindgraph** 서비스에서 사용자 컨텍스트를 WebClient로 조회해 응답 품질을 높입니다.
- Kafka `post.created` 이벤트를 소비하여 AI 댓글을 생성하고 community 서비스 REST API에 등록합니다.
- Kafka `graph.updated` 이벤트를 소비하여 내부 상태를 갱신합니다.
- 챗 세션은 Redis(DB index 2)에 저장됩니다.

---

## 기술 스택

| 항목 | 내용 |
|------|------|
| 언어 / 런타임 | Java 21 |
| 프레임워크 | Spring Boot 3.4.1 · **Spring WebFlux (리액티브, 논블로킹)** |
| 빌드 | Gradle |
| 메시지 브로커 | Apache Kafka |
| 캐시 / 세션 | Redis (DB index 2) |
| 서비스 포트 | 8084 |
| 테스트 | Testcontainers (Redis + Kafka) · RestAssured · mindgraph/community 스텁 (9 tests) |

---

## 빌드 & 테스트

> 통합 테스트에 **Docker**가 필요합니다 (Testcontainers가 Redis·Kafka 컨테이너를 자동 실행합니다).

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
./gradlew build
```

---

## 주요 API

모든 엔드포인트는 서비스 내부 전용(`/internal`)입니다.

### 엔드포인트 목록

| 메서드 | 경로 | 설명 |
|--------|------|------|
| `POST` | `/internal/counseling/sessions` | 새 챗 세션 생성 |
| `POST` | `/internal/counseling/sessions/{id}/messages` | 메시지 전송 및 AI 답변 수신 |

`personaKey` 허용 값: `empathic` · `analytical` · `sincere` · `hopeful`

### curl 예시

```bash
# 1. 세션 생성
curl -s -X POST http://localhost:8084/internal/counseling/sessions \
  -H "Content-Type: application/json" \
  -d '{"userId": "user-001", "personaKey": "empathic"}' | jq .
# → {"sessionId": "<uuid>"}

# 2. 메시지 전송
SESSION_ID="<위에서 받은 sessionId>"
curl -s -X POST "http://localhost:8084/internal/counseling/sessions/${SESSION_ID}/messages" \
  -H "Content-Type: application/json" \
  -d '{"personaKey": "empathic", "userId": "user-001", "message": "오늘 많이 힘들었어요."}' | jq .
# → {"reply": "..."}
```

---

## 이벤트

| 방향 | 토픽 | 설명 |
|------|------|------|
| 소비 (Consume) | `post.created` | 새 게시글 감지 → AI 댓글 생성 → community 서비스에 댓글 등록 |
| 소비 (Consume) | `graph.updated` | mindgraph 업데이트 감지 → 내부 상태 갱신 |

> `comment.created` 이벤트는 community 서비스가 댓글 등록 후 직접 발행합니다.

---

## Docker

```bash
# 이미지 빌드
docker build -t tainted-spring/counseling:0.1.0 .

# 컨테이너 실행 (Kafka · Redis · mindgraph · community 서비스 실행 중이라고 가정)
docker run -p 8084:8084 \
  -e SPRING_PROFILES_ACTIVE=docker \
  tainted-spring/counseling:0.1.0
```

이미지 태그: **`tainted-spring/counseling:0.1.0`**

---

## 라이선스

[MIT License](LICENSE) © 2026 baekchangjoon
