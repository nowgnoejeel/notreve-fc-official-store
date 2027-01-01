# 1-5 ③ 전체 실행, 지표, README, 기술 결정 기록 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 승인됨 (2027-01-01). 실행 방식은 직접 구현(`superpowers:executing-plans`)

**Goal:** 저장소를 새로 받은 사람이 `docker compose up` 한 번으로 예시 상품과 주문이 있는 스토어를 실행하고, README와 기술 결정 기록으로 구조와 이유를 확인한다.

**Architecture:** 스토어는 관리 포트 8081에서 상태와 Prometheus 지표를 공개한다. 루트의 `compose.yaml`이 세 앱을 빌드해 전용 볼륨과 함께 실행하고, 한 번 실행되고 끝나는 컨테이너가 스토어 API로 예시 주문을 만든다. CI의 E2E도 이 Compose로 실행한다.

**Tech Stack:** 지금 쓰는 것에 `micrometer-registry-prometheus`와 테스트용 `spring-boot-micrometer-metrics-test`만 더한다(버전은 Spring Boot BOM). 컨테이너는 `eclipse-temurin:25-jdk`/`25-jre`, `node:26-slim`, 예시 주문은 `node:26-alpine`

**Spec:** `docs/superpowers/specs/2027-01-01-run-metrics-docs-design.md`

## 구현 방식으로 정한 것

| 항목 | 내용 | 이유 |
|---|---|---|
| 관리 포트의 주소 | 기본은 `127.0.0.1:8081`, 컨테이너에서만 `0.0.0.0` | 지표에는 로그인이 없으므로 `bootRun`에서도 밖에 열지 않는다 |
| 시작 완료 확인 | `/actuator/health/readiness` | 예시 계정과 상품을 다 만든 뒤에 정상이 된다 |
| 메일 지표 | `store.emails.send`, 태그 `outcome`은 `success`나 `failure` | `EmailService`에서 재면 DB 처리 시간이 빠지고, 메일 대역을 쓰는 기존 테스트로 검증할 수 있다 |
| 시간 구간의 최댓값 | API 10초, 결제 호출 6초, 메일 15초 | 결제 호출은 5초, 메일은 단계마다 5초에서 포기한다. 구간 수가 끝없이 늘지 않는다 |
| 예시 주문의 실패 | 항상 종료 코드 0으로 끝낸다 | 2027-01-01에 확인했다. 0이 아니면 이 컨테이너를 기다리는 화면이 시작되지 않는다. 0이면 `up --wait`도 성공한다 |
| 예시 주문의 반복 | `up`을 할 때마다 다시 실행되므로, 예시 고객의 주문이 하나라도 있으면 바로 끝낸다 | 같은 날 확인했다 |
| 상품 사진 폴더 | `docs/product-image/README.md`만 커밋해 폴더를 항상 둔다 | 폴더가 없으면 컨테이너 빌드가 실패한다. README에는 사진의 이름 규칙을 적는다 |
| 화면 컨테이너 | `next start`로 실행하고 `standalone` 출력은 쓰지 않는다 | 이미지는 커지지만 `public/local/`을 찾는 코드와 설정을 바꾸지 않는다 |
| 브랜치 | 지표는 `feature/metrics`, 컨테이너·예시 주문·CI는 `feature/full-compose`, 문서 두 작업은 `develop`에 직접 | 프로젝트의 Git 규칙 |

백로그 확인: "로컬 이미지 폴더의 위치"를 Task 2에서 끝내고 지운다.

## Global Constraints

- Redis, 캐시, Prometheus 서버, 모니터링 화면을 넣지 않는다. DB 구조와 고객·관리자 API는 바꾸지 않는다.
- 모든 포트는 `127.0.0.1`에만 연다: 화면 3000, 스토어 8080, 관리 8081, Mailpit 8025. MySQL과 결제 서버는 열지 않는다.
- 개발용 `infra/docker/compose.yaml`과 그 볼륨(`notreve-fc-official-store_mysql-data`), `apps/api/.local/images`를 바꾸지 않는다.
- 지표에 주문번호, 결제 번호, 이메일을 넣지 않는다.
- `docs/ui-references/`는 커밋하지 않고 컨테이너에도 넣지 않는다.
- 화면에 나오는 예시 데이터는 영국식 영어, 주석·로그·문서는 한국어로 쓴다.
- 사용자가 켜 둔 3000, 8080, 9090, 3306, 8025의 프로세스와 컨테이너를 끄지 않는다. 확인할 때는 아래 "검사 환경"을 쓴다.
- 커밋과 병합은 메시지를 먼저 승인받고, 커밋마다 `docs/progress.md`를 함께 갱신한다.

### 검사 환경

`$CLAUDE_JOB_DIR/tmp/check.compose.yaml`을 만들어 다른 포트와 다른 프로젝트 이름으로 실행한다. 끝나면 `down -v`로 지운다.

```yaml
services:
  web:     { ports: !override ["127.0.0.1:3100:3000"] }
  store:   { ports: !override ["127.0.0.1:18080:8080", "127.0.0.1:18081:8081"] }
  mailpit: { ports: !override ["127.0.0.1:18025:8025"] }
```

```bash
docker compose -p nfc-check -f compose.yaml -f $CLAUDE_JOB_DIR/tmp/check.compose.yaml up -d --build --wait
```

## Review Focus

1. 결제 서버가 늦게 켜지거나 꺼져 있음: 예시 주문이 빠져도 화면과 스토어는 열리고 이유가 로그에 남음 (Task 3)
2. `down` 뒤 다시 `up`: 주문이 두 배가 되지 않고 등록한 이미지가 그대로 보임 (Task 3)
3. 상품 사진이 없는 새 저장소: 빌드가 성공하고 그림으로 나옴 (Task 2)
4. 결제 호출이 시간 초과되거나 메일이 실패함: 지표에서 빠지지 않고 실패로 기록됨 (Task 1)
5. 고객용 주소로 지표를 요청하거나 화면의 중계를 거쳐 요청함: 내용이 나오지 않음 (Task 1, 2)

## 파일 구조

| 파일 | 책임 |
|---|---|
| `compose.yaml` | 전체 실행 |
| `.dockerignore` | 세 앱의 소스와 `docs/product-image/`만 빌드에 보낸다 |
| `infra/docker/{store,payment-gateway,web}.Dockerfile` | 앱별 컨테이너. 빌드 기준 폴더는 모두 저장소의 루트 |
| `infra/docker/sample-orders.mjs` | 예시 주문 생성. Node.js 내장 기능만 쓴다 |
| `docs/product-image/README.md` | 상품 사진의 폴더와 이름 규칙 |
| `docs/decisions/*.md` | 기술 결정 기록 |
| `README.md`, `docs/images/*.png` | 소개와 화면 캡처 |

스토어의 기준 경로는 `apps/internal/service/apps/api/src`이고, 자바 파일은 `main/java/com/notrevefc/store`, 테스트는 `test/java/com/notrevefc/store` 아래다.

---

### Task 1: 지표와 관리 포트

**브랜치:** `develop`에서 `feature/metrics`

**Files:**
- Modify: `apps/api/build.gradle`, `application.yaml`, `member/security/SecurityConfig.java`, `notification/application/EmailService.java`
- Test: Create `MetricsTest.java`. Modify `IntegrationTest.java`, `StoreApplicationTest.java`, `member/LoginTest.java`, `notification/EmailTest.java`, `payment/HttpPaymentGatewayTest.java`

**Interfaces:**
- Produces: `GET :8081/actuator/prometheus`, `GET :8081/actuator/health`, `GET :8081/actuator/health/readiness`. 환경 변수 `MANAGEMENT_SERVER_ADDRESS`로 여는 주소를 바꾼다. 지표 이름은 `http_server_requests_seconds`, `http_client_requests_seconds`, `store_emails_send_seconds`

- [ ] **Step 1: 실패하는 테스트를 쓴다.** `IntegrationTest`에 `management.server.port=0`을 더해 동시에 뜬 테스트의 포트가 겹치지 않게 한다. 관리 주소는 `@LocalManagementPort`와 `RestClient`로 호출한다.

| 테스트 | 확인 |
|---|---|
| `MetricsTest.관리_포트에서_지표를_보여준다` (`@AutoConfigureMetrics`) | 상품 목록을 HTTP로 한 번 조회한 뒤 `/actuator/prometheus` → 200, `http_server_requests_seconds_bucket`과 `uri="/api/products"`가 있음 |
| `MetricsTest.고객용_포트에서는_지표를_볼_수_없다` | `/actuator/prometheus`, `/actuator/health` → 200이 아니고 본문에 `http_server_requests`가 없음. 관리자로 로그인해도 같음 |
| `MetricsTest.관리_포트에는_상태와_지표만_있다` | `/actuator/env`, `/actuator/heapdump`, `/api/products` → 200이 아님 |
| `StoreApplicationTest.상태_확인_API가_UP을_반환한다` | 관리 포트의 `/actuator/health`와 `/actuator/health/readiness` → 200 `UP` |
| `EmailTest.메일_서버가_꺼져도_상태_확인은_정상이다` | 관리 포트에서 그대로 `UP` |
| `EmailTest.메일_발송_시간을_성공과_실패로_나눠_잰다` | 한 번 성공, 한 번 실패 → `store.emails.send`의 횟수가 `outcome`별로 1씩 늘고 태그는 `outcome`뿐 |
| `HttpPaymentGatewayTest.결제사_호출_시간을_잰다` | 승인, 조회, 환불 → `http.client.requests`의 `uri`가 `/payments`, `/payments/{reference}`, `/payments/{reference}/refunds`. 어느 태그에도 결제 번호가 없음 |
| `HttpPaymentGatewayTest.시간을_넘긴_호출도_실패로_잰다` | 응답 제한을 넘김 → 횟수 1, `outcome=UNKNOWN`, `exception=ResourceAccessException` |

`HttpPaymentGatewayTest.GatewayOnly`에는 `ObservationAutoConfiguration`, `MetricsAutoConfiguration`, `SimpleMetricsExportAutoConfiguration`, `RestClientObservationAutoConfiguration`을 더한다. `LoginTest`는 CSRF 쿠키를 `/actuator/health` 대신 `/api/products`에서 받는다.

- [ ] **Step 2: 실패를 확인한다.** `./gradlew :apps:api:test --tests '*MetricsTest' --tests '*StoreApplicationTest' --tests '*EmailTest' --tests '*HttpPaymentGatewayTest'` → 새 테스트가 실패
- [ ] **Step 3: 구현한다.**
  - `application.yaml`: `management.server.port: 8081`, `management.server.address: 127.0.0.1`, 공개 목록 `health,prometheus`, `management.endpoint.health.probes.enabled: true`, 세 지표의 `management.metrics.distribution.percentiles-histogram`을 `true`로, `maximum-expected-value`를 위 표의 값으로 둔다.
  - `SecurityConfig`: `/actuator/health/**`와 `/actuator/prometheus`를 허용한다. 고객용 포트에는 주소 자체가 없어 404가 된다.
  - `EmailService`: 생성자에 `MeterRegistry`를 더하고 `sender.send`만 감싸 잰다. 실패해도 시간을 남긴다.
- [ ] **Step 4: 통과를 확인한다.** `./gradlew build` → `BUILD SUCCESSFUL`. `ModularityTest`도 포함된다.
- [ ] **Step 5: 커밋** `feat(metrics): 요청, 결제 호출, 메일 발송 지표 공개` 후 `develop`에 병합

### Task 2: 전체 실행 Compose

**브랜치:** `develop`에서 `feature/full-compose`. Task 4까지 쓴다.

**Files:**
- Create: `compose.yaml`, `.dockerignore`, `infra/docker/{store,payment-gateway,web}.Dockerfile`, `docs/product-image/README.md`
- Modify: `.gitignore`, `docs/backlog.md`

**Interfaces:**
- Consumes: Task 1의 readiness 주소와 `MANAGEMENT_SERVER_ADDRESS`
- Produces: Compose 프로젝트 `notreve-fc-demo`, 서비스 `mysql`, `mailpit`, `payment-gateway`, `store`, `web`, 볼륨 `mysql-data`, `product-images`. 컨테이너 안의 스토어 주소는 `http://store:8080`

- [ ] **Step 1: 저장소 설정을 바꾼다.** `.gitignore`의 `docs/product-image/`를 `docs/product-image/*`와 `!docs/product-image/README.md`로 바꾼다. `.dockerignore`는 전부 제외한 뒤 `apps`와 `docs/product-image`만 넣고, `build`, `.gradle`, `.local`, `node_modules`, `.next`, `test-results`, `playwright-report`를 다시 뺀다. 확인: `git status`에 상품 사진이 나오지 않는다.
- [ ] **Step 2: Dockerfile 세 개를 쓴다.** 빌드와 실행 단계를 나누고 root가 아닌 사용자로 실행한다. Gradle과 npm의 내려받은 파일은 BuildKit 캐시에 둔다.
  - `store`: `bootJar`를 만들고 `docs/product-image`를 `/app/sample-images`로 복사한다. `/data/images`를 실행 사용자의 소유로 미리 만들어야 새 볼륨에 쓸 수 있다.
  - `payment-gateway`: `bootJar`만 실행한다.
  - `web`: 빌드 인자 `API_URL`로 `next build`를 하고 `public/`을 포함해 `next start`로 실행한다.
- [ ] **Step 3: `compose.yaml`을 쓴다.**

| 서비스 | 환경 변수 | 시작 조건 |
|---|---|---|
| `mysql` | 개발용과 같은 이미지, 계정, healthcheck | |
| `payment-gateway` | `SERVER_ADDRESS=0.0.0.0`, `FAKEPAY_NOTIFICATIONURL=http://store:8080/api/payments/notifications` | |
| `store` | `SPRING_PROFILES_ACTIVE=local`, `SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/store`, `SPRING_HTTP_SERVICECLIENT_PAYMENT_BASEURL=http://payment-gateway:9090`, `SPRING_MAIL_HOST=mailpit`, `MANAGEMENT_SERVER_ADDRESS=0.0.0.0`, `STORE_IMAGES_DIRECTORY=/data/images`, `STORE_SAMPLEIMAGES_DIRECTORY=/app/sample-images` | `mysql`이 정상 |
| `web` | 빌드 인자와 실행 환경 모두 `API_URL=http://store:8080` | `store`가 정상 |

  `store`의 healthcheck는 `/actuator/health/readiness`, `web`은 첫 화면의 200을 본다.
- [ ] **Step 4: 검사 환경에서 확인한다.**

| 상황 | 기대 결과 |
|---|---|
| `up -d --build --wait` | 종료 코드 0. `/`, `/products`, `/images/…`, `/swagger-ui.html`이 열림 |
| `git clone`으로 임시 폴더에 새로 받아 빌드 | 성공하고 홈 유니폼 사진이 그림으로 나옴 |
| 상품 사진이 있는 지금 폴더에서 빌드 | 홈 유니폼 사진이 6장 |
| `localhost:3100/actuator/prometheus`, `localhost:18080/actuator/prometheus` | 404 |
| `docker compose exec store id -u` | 0이 아님 |
| `docker compose port mysql 3306`, `port payment-gateway 9090` | 열린 포트 없음 |
| 관리자로 사진을 올린 뒤 `down` → `up` | 같은 주소의 사진이 200 |
| 실행 전후의 개발용 DB `select count(*) from product_image`와 `.local/images`의 파일 수 | 같음 |

- [ ] **Step 5: 백로그에서 이미지 폴더 항목을 지우고 커밋한다.** `build(docker): 전체 스토어를 한 번에 실행하는 Compose 추가`

### Task 3: 예시 주문

**Files:**
- Create: `infra/docker/sample-orders.mjs`
- Modify: `compose.yaml`

**Interfaces:**
- Consumes: Task 2의 `store`, `payment-gateway`
- Produces: 서비스 `sample-orders`. `web`은 이 서비스가 `service_completed_successfully`일 때 시작한다. 스크립트는 환경 변수 `API_URL`과 `PAYMENT_GATEWAY_URL`을 받는다.

- [ ] **Step 1: 스크립트를 쓴다.** 고객 `fan@notrevefc.local`, 관리자 `admin@notrevefc.local`로 로그인해 기존 API만 호출한다. CSRF는 첫 GET으로 받은 `XSRF-TOKEN` 쿠키를 `X-XSRF-TOKEN` 헤더로 보낸다. 선수와 배지의 ID는 상품 상세에서 이름으로 찾는다. 카드는 `tok_approve`, 총액은 `/api/checkout`의 값을 보낸다.

  배송지: `Sample Fan`, `0151 000 0000`, `GB`, `1 Example Street`, `Liverpool`, `L1 1AA`. 이미 있으면 그것을 쓴다.

  최신순 목록의 맨 위에 처리할 주문이 오도록 아래 순서로 만든다.

| 순서 | 마지막 상태 | 상품 | 총액 |
|---|---|---|---|
| 1 | `DELIVERED` | 2026-27 Goalkeeper Shirt XL, PICKFORD 1, 배지 RL Player And No Room For Racism | £116.95 |
| 2 | `SHIPPED` | Crest Hoodie M, Crest Beanie | £69.95 |
| 3 | `CANCELLED` (고객 취소) | Crest Backpack | £34.95 |
| 4 | `MARKING` | 2026-27 Third Replica Shirt L, 배지 Reimerp League Player | £67.95 |
| 5 | `PREPARING` | 2026-27 Home Replica Shirt M, GREALISH 10 | £59.95 |
| 6 | `PAID` | Classic Scarf 2개 | £34.95 |

  택배사는 `Royal Mail`, 송장번호는 `SAMPLE0001GB`, `SAMPLE0002GB`. 결제한 뒤 `PAID`가 아니면 그 주문은 더 진행하지 않는다. 오류가 나면 어느 주문의 어느 요청인지 한국어로 남기고 멈춘다. 어떤 경우에도 종료 코드는 0이다.
- [ ] **Step 2: Compose에 더한다.** `node:26-alpine`에 스크립트를 읽기 전용으로 연결한다. `store`가 정상이고 `payment-gateway`가 시작된 뒤 실행한다. 결제 서버가 정상이 아니어도 화면을 막지 않도록 `service_started`로만 기다리고, 첫 주문을 만들기 전에 스크립트가 최대 30초까지 결제 서버의 연결을 확인한다.
- [ ] **Step 3: 검사 환경에서 확인한다.**

| 상황 | 기대 결과 |
|---|---|
| 처음 `up` | 관리자 주문 6건, 상태와 총액이 표와 같음. Mailpit에 9통(확정 6, 발송 2, 취소 1). 30초 안에 취소 주문의 환불이 완료 |
| 재고 | 취소한 상품은 50개 그대로, 나머지는 주문한 만큼 줄고 선점은 0 |
| 다시 `up`, `down` 뒤 `up` | 여전히 6건이고 로그에 이미 있어 건너뛴다고 남음 |
| `down -v` 뒤 `up` | 다시 6건 |
| 결제 서버의 명령을 `sleep infinity`로 바꿔 처음 실행 | 종료 코드 0, 화면이 열리고 로그에 결제 서버에 연결하지 못했다고 남음. 주문은 0건이라 결제 서버를 고친 뒤 다시 `up`을 하면 6건이 생김 |
| 지표 | `http_client_requests_seconds_count`와 `store_emails_send_seconds_count`가 있음 |

- [ ] **Step 4: 구현하며 달라진 환경 변수나 순서를 설계 문서에 반영하고 커밋한다.** `feat(docker): 상태별 예시 주문 추가`

### Task 4: CI의 E2E를 전체 실행으로 바꾸기

**Files:**
- Modify: `.github/workflows/ci.yml`, `apps/internal/client/apps/web/playwright.config.ts`

- [ ] **Step 1: 검사 환경에서 E2E를 먼저 돌린다.** 기존 `.superpowers/sdd/2027-01-01-phase1-5b-admin-web/`의 `playwright.mirror.ts` 방식으로 3100에 연결한다. 고객 58개, 관리자 38개가 통과해야 한다. 예시 주문 때문에 실패하면 테스트가 처음 데이터의 개수에 기댄 부분만 고친다.
- [ ] **Step 2: CI를 바꾼다.** `e2e` 작업에서 Java 설치, 두 서버의 빌드와 실행, 화면 빌드를 지우고 루트에서 `docker compose up -d --build --wait`를 실행한다. API 타입 확인과 Playwright는 그대로 둔다. 실패하면 `docker compose logs`를 파일로 남겨 함께 올린다. Playwright의 `reuseExistingServer`는 `true`로 바꿔 켜져 있는 화면을 쓴다.
- [ ] **Step 3: 커밋** `ci: E2E를 전체 실행 Compose로 실행`. 승인받아 `develop`에 병합하고 푸시한 뒤 CI 네 작업이 모두 통과하는지 확인한다.

### Task 5: 기술 결정 기록

**브랜치:** 문서만 바꾸므로 `develop`

**Files:** Create `docs/decisions/` 아래 6개

| 파일 | 근거로 읽을 것 |
|---|---|
| `0001-modular-monolith.md` | 1단계 설계 4장, `ModularityTest` |
| `0002-stock-concurrency.md` | 1-2와 1-3 계획의 결정과 Global Constraints, `StockService`, 동시 주문 테스트 |
| `0003-payment-outside-transaction.md` | 1-4 ① 계획, `OrderPaymentService`, `PaymentService` |
| `0004-synchronous-payment-events.md` | 1-4 ① 계획, `PaymentResultListener` |
| `0005-email-outbox.md` | 1-4 ② 계획, `EmailService`, `OrderEmailListener` |
| `0006-session-in-mysql.md` | 1단계 설계 6장, 1-1 계획 |

- [ ] **Step 1: 여섯 개를 쓴다.** 제목은 상황, 선택지, 결정과 이유, 감수한 단점, 관련 코드와 테스트로 통일한다. 한 쪽 안팎으로 쓴다. 승인된 문서에 없는 이유가 필요하면 지어내지 않고 사용자에게 묻는다.
- [ ] **Step 2: 확인한다.** 연결한 코드와 테스트가 실제로 있고, 적은 내용이 지금 코드와 같다. 측정하지 않은 성능 효과를 적지 않았다.
- [ ] **Step 3: 사용자가 읽은 뒤 커밋** `docs: 주요 기술 결정 기록 추가`

### Task 6: README

**Files:** Create `README.md`, `docs/images/{home,product,admin-orders,admin-order}.png`. Modify `docs/progress.md`

- [ ] **Step 1: 화면을 캡처한다.** 새로 받은 저장소를 검사 환경에서 실행해 1280px 폭으로 찍는다. 상품 사진을 커밋할 때 다시 찍는 일을 `docs/backlog.md`의 상품 사진 항목에 더한다.
- [ ] **Step 2: README를 쓴다.** 설계 7장의 순서와 밝힐 내용을 따른다. 다음을 빠뜨리지 않는다.
  - 필요한 것은 Docker뿐이고, 첫 실행은 내려받고 빌드하느라 오래 걸린다.
  - 주소 네 개(화면, API 문서, 메일, 지표)와 예시 계정 두 개, 테스트 카드 7개의 결과
  - 시연 직전의 초기화 명령 `docker compose down -v && docker compose up`, 그 이유인 결제 기록 소실
  - 개발 환경과 포트가 겹친다는 것, 개발용 실행 방법
  - 상품 이미지를 서버 디스크에 두는 한계
- [ ] **Step 3: 그대로 따라 해 확인한다.** 새로 받은 저장소에서 README의 명령을 순서대로 실행하고, 시연 순서를 브라우저에서 끝까지 진행한다. 링크를 모두 연다. 포트가 겹치면 사용자에게 켜 둔 서버를 잠시 꺼도 되는지 묻는다.
- [ ] **Step 4: 사용자가 읽은 뒤 커밋** `docs: README 추가`
- [ ] **Step 5: 1단계를 마무리한다.** 1단계 설계 9장의 완료 기준을 하나씩 확인해 결과를 보고한다. `release/0.1.0`을 만들어 `main`에 병합하고 `v0.1.0` 태그를 붙일지, 공개 서버 배포를 할지(백로그) 사용자에게 묻는다.
