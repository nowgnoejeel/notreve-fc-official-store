# Notreve FC 공식 스토어

축구단 공식 스토어의 판매 업무를 구현한 백엔드 포트폴리오입니다. 에버튼 공식 스토어를 레퍼런스로 삼아 회원, 상품, 재고, 유니폼 마킹, 장바구니, 주문, 결제, 환불, 배송, 메일과 관리자 업무를 다룹니다.

정상 흐름보다 어긋나는 상황에 공을 들였습니다.

- 마지막 한 벌에 100명이 동시에 주문해도 한 건만 성공합니다.
- 결제는 승인됐는데 응답이 유실되면, 실패로 처리하지 않고 결제 서버에 조회해 확정합니다.
- 주문이 만료된 뒤 승인이 도착하면, 재고가 있으면 확정하고 없으면 자동으로 환불합니다.
- 메일 서버가 꺼져 있어도 주문은 완료되고, 복구되면 메일을 보냅니다.

**기술:** Java 25, Spring Boot 4.2, JPA, MySQL 9.7, Spring Modulith, Flyway, Testcontainers / Next.js 16, TypeScript, Playwright

> 에버튼 FC와 관계없는 비영리 포트폴리오입니다. 로고와 배너는 레퍼런스의 이미지를 수정한 것입니다. 결제와 메일은 가짜 연동이며, 실제로 결제되거나 메일이 나가지 않습니다.

## 실행

Docker만 있으면 됩니다. Java와 Node.js는 설치하지 않아도 됩니다.

```bash
git clone https://github.com/nowgnoejeel/notreve-fc-official-store.git
cd notreve-fc-official-store/infra/docker/prod
docker compose up
```

첫 실행은 이미지를 내려받고 빌드하느라 몇 분 걸립니다. 예시 상품과 상태별 주문까지 만든 뒤 화면이 열립니다.

| 주소 | 내용 |
|---|---|
| http://localhost:3000 | 고객과 관리자 화면 |
| http://localhost:8025 | 스토어가 보낸 메일 (Mailpit) |
| http://localhost:8080/swagger-ui.html | API 문서 |
| http://localhost:8081/actuator/prometheus | 지표 |

| 예시 계정 | 비밀번호 | 로그인하면 |
|---|---|---|
| `fan@notrevefc.local` | `password1!` | 고객 화면. 배송지 하나와 상태별 주문 6건이 있습니다 |
| `admin@notrevefc.local` | `password1!` | 관리자 화면 |

데이터는 껐다 켜도 남습니다. 단, Mailpit이 받은 메일은 사라지고, **가짜 결제 서버는 결제 기록을 메모리에만 두므로, 다시 켜면 그 전에 결제한 주문은 환불되지 않습니다.** 시연하기 직전에는 같은 폴더에서 처음 상태로 되돌리세요. 이 스토어의 DB와 등록한 상품 이미지가 모두 지워집니다.

```bash
docker compose down -v && docker compose up
```

## 시연 순서

1. **구매:** `fan@notrevefc.local`로 로그인해 `2026-27 Home Replica Shirt`를 엽니다. 사이즈를 고르고 `Customise`에서 선수를 골라 장바구니에 담습니다. `Checkout`에서 마킹 상품의 취소 제한에 동의하고, 테스트 카드 `Approved`로 결제합니다. 주문이 `Paid`가 됩니다.
2. **관리자 처리:** 로그아웃하고 `admin@notrevefc.local`로 로그인합니다. `Orders`에서 방금 주문을 열어 `Start Preparing` → `Start Customising` → `Mark as Dispatched`(택배사와 송장번호 입력) → `Mark as Delivered` 순서로 처리합니다.
3. **메일 확인:** http://localhost:8025 에서 주문 확정 메일과 발송 메일을 봅니다. 메일은 최대 10초 정도 뒤에 발송을 시작합니다.

### 결제 상황별 테스트 카드

실제 카드번호는 받지 않습니다. 결제 화면에서 재현할 상황을 고릅니다.

| 카드 | 결과 |
|---|---|
| `Approved` | 바로 결제가 완료됩니다 |
| `Declined` | 주문이 결제 실패로 끝나고 선점한 재고가 풀립니다. 장바구니는 남습니다 |
| `Approved, response lost` | 응답을 받지 못해 `Confirming Payment`로 남았다가, 결제 서버를 조회해 `Paid`로 확정합니다 |
| `Duplicate notification` | 같은 결제 알림이 세 번 와도 한 번만 처리합니다 |
| `Refund fails` | 결제는 완료됩니다. 취소하면 환불이 실패해 간격을 늘리며 다섯 번 시도하고, 모두 실패하면 약 2시간 36분 뒤 관리자의 `Payment Reviews`에 올립니다. 마킹한 상품은 고객이 취소할 수 없으니 마킹 없이 주문하세요 |
| `Amount mismatch` | 승인 금액이 주문 금액과 달라 주문을 취소하고 환불하며, `Payment Reviews`에 올립니다 |
| `Late approval` | 30분 뒤 주문이 만료되고 `Payment Reviews`에 올라갑니다. 약 35분 뒤 승인되면 재고가 있을 때 확정하고, 없으면 환불합니다 |

## 화면

저장소를 새로 받아 실행했을 때의 화면입니다. 상품 사진은 아직 저장소에 없어 그림으로 나옵니다.

| 홈 | 상품 |
|---|---|
| ![고객 화면의 홈](docs/images/home.png) | ![유니폼 상품 화면](docs/images/product.png) |

| 관리자 주문 목록 | 관리자 주문 상세 |
|---|---|
| ![관리자 주문 목록](docs/images/admin-orders.png) | ![관리자 주문 상세](docs/images/admin-order.png) |

## 구조

```mermaid
flowchart LR
    browser[브라우저] --> web[Next.js 화면]
    web --> store[스토어<br/>Spring Boot 모놀리스]
    store --> mysql[(MySQL)]
    store -- 승인, 조회, 환불 --> pay[가짜 결제 서버]
    pay -- 결제 알림 --> store
    store -- SMTP --> mail[Mailpit]
```

스토어는 업무별 모듈로 나눈 모놀리스입니다. 모듈은 서로 공개한 타입만 쓰고 순환 의존을 금지하며, 이 규칙을 Spring Modulith 테스트로 검사합니다.

| 모듈 | 책임 |
|---|---|
| `member` | 가입, 로그인, 권한, 배송지 |
| `catalog` | 상품, 사이즈, 카테고리, 가격, 마킹, 검색 |
| `inventory` | 재고, 선점, 변경 이력 |
| `cart` | 장바구니 |
| `order` | 주문 생성, 상태 변경, 취소, 만료 |
| `payment` | 승인, 조회, 환불, 결제 알림, 확인 목록 |
| `shipping` | 송장번호와 배송 상태 |
| `notification` | 메일 저장과 발송 |

```
apps/
├─ external/payment-gateway/   가짜 결제 서버. 스토어와 코드를 공유하지 않습니다
└─ internal/
   ├─ client/                  Next.js 화면과 API 타입
   └─ service/apps/api/        스토어
infra/docker/
├─ common/                     MySQL과 Mailpit의 공통 설정
├─ dev/                        개발용 Compose
└─ prod/                       전체 실행용 Compose와 예시 주문
docs/                          설계와 기술 결정 기록
```

## 기술 결정 기록

선택지를 비교한 이유와 감수한 단점을 관련 코드, 테스트와 함께 적었습니다.

1. [업무별 모듈 구조의 모놀리스](docs/decisions/0001-modular-monolith.md)
2. [재고 동시성 제어](docs/decisions/0002-stock-concurrency.md)
3. [트랜잭션 밖의 결제 호출과 결과 불명 처리](docs/decisions/0003-payment-outside-transaction.md)
4. [결제 결과를 전달하는 동기 이벤트](docs/decisions/0004-synchronous-payment-events.md)
5. [DB에 저장한 뒤 보내는 메일](docs/decisions/0005-email-outbox.md)
6. [MySQL 세션](docs/decisions/0006-session-in-mysql.md)

업무 규칙 전체는 [1단계 설계](docs/superpowers/specs/2026-12-30-store-roadmap-and-phase1-design.md)에 있습니다.

### 알고 있는 한계

- 상품 이미지를 서버의 디스크에 저장합니다. 서버를 여러 대로 늘리려면 공유 저장소가 필요합니다.
- 성능은 아직 측정하지 않았습니다. 4단계에서 부하 테스트로 한계를 찾습니다.
- 전체 실행은 시연용입니다. 예시 계정의 비밀번호가 공개되어 있어 모든 포트를 `127.0.0.1`에만 엽니다.

## 테스트

업무 흐름은 Testcontainers로 띄운 실제 MySQL에서 검증합니다. CI는 백엔드와 화면의 빌드와 테스트를 실행하고, 위의 Compose로 전체 스토어를 띄워 E2E까지 확인합니다.

| 확인하는 상황 | 테스트 |
|---|---|
| 재고 1개에 100명이 동시에 주문 | [`OrderCreateTest`](apps/internal/service/apps/api/src/test/java/com/notrevefc/store/order/OrderCreateTest.java) |
| 응답 유실, 중복 알림, 만료와 승인이 겹침 | [`PaymentResultTest`](apps/internal/service/apps/api/src/test/java/com/notrevefc/store/payment/PaymentResultTest.java) |
| 만료된 뒤의 승인 | [`LateApprovalTest`](apps/internal/service/apps/api/src/test/java/com/notrevefc/store/payment/LateApprovalTest.java) |
| 메일 서버 장애와 복구 | [`OrderEmailTest`](apps/internal/service/apps/api/src/test/java/com/notrevefc/store/notification/OrderEmailTest.java) |
| 모듈 경계 | [`ModularityTest`](apps/internal/service/apps/api/src/test/java/com/notrevefc/store/ModularityTest.java) |
| 구매부터 배송 완료까지의 화면 | [`e2e`](apps/internal/client/apps/web/e2e) |

Java 25와 Docker가 있으면 백엔드 테스트를 직접 실행할 수 있습니다.

```bash
cd apps/internal/service && ./gradlew build
```

## 지표

관리 포트 8081에서 Prometheus 형식으로 공개합니다. 고객용 포트에서는 볼 수 없습니다. p95와 p99를 계산할 수 있게 시간 분포를 함께 남깁니다.

| 지표 | 내용 |
|---|---|
| `http_server_requests_seconds` | API 요청의 횟수, 시간, 응답 코드 |
| `http_client_requests_seconds` | 결제 서버의 승인, 조회, 환불 호출 |
| `store_emails_send_seconds` | 메일 발송. `outcome`으로 성공과 실패를 나눕니다 |

Prometheus 서버와 모니터링 화면은 4단계에서 더합니다.

## 개발 환경

전체 실행과 포트가 겹치므로 둘 중 하나만 켭니다. Java 25, Node.js 26, Docker가 필요하며, 아래 명령은 각각 다른 터미널에서 저장소의 루트를 기준으로 실행합니다.

```bash
# MySQL과 Mailpit
docker compose -f infra/docker/dev/compose.yaml up -d --wait

# 가짜 결제 서버
cd apps/external/payment-gateway && ./gradlew bootRun

# 스토어
cd apps/internal/service && ./gradlew :apps:api:bootRun --args='--spring.profiles.active=local'

# 화면
cd apps/internal/client && npm ci && npm run dev
```

개발용 DB는 전체 실행과 따로 저장하며, 예시 주문은 만들지 않습니다.

## 로드맵

| 단계 | 내용 | 상태 |
|---|---|---|
| 1. 판매 핵심 | 회원, 카탈로그, 재고, 마킹, 장바구니, 주문, 결제, 취소, 관리자 | 구현 완료 |
| 2. 판매 후 업무 | 배송 추적, 부분 반품과 환불, 알림, 매출 집계 | 예정 |
| 3. 판매 확장 | 예약 판매, 프로모션, 기프트카드, 지역별 배송, 다국어와 다중 통화 | 예정 |
| 4. 발매 트래픽 | 부하 테스트, 병목 분석, 측정에 근거한 개선 | 예정 |
