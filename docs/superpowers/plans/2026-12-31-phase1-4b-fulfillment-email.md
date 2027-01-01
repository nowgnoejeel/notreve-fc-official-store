# 1-4 ② 주문 취소, 배송 상태, 이메일 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 승인됨, 구현 완료 (2026-12-31). 실행 방식은 직접 구현(`superpowers:executing-plans`)

**Goal:** 관리자가 결제된 주문을 준비, 마킹, 발송, 배송 완료까지 처리하고, 고객과 관리자가 발송 전 주문을 취소하면 환불과 재고 복구가 함께 이뤄진다. 주문 확정, 발송, 취소는 이메일로 알리며, 메일 서버가 꺼져 있어도 주문은 막히지 않는다.

**Architecture:** 주문 상태는 `order`가 바꾸고, 송장은 새 `shipping` 모듈이 저장한다. `order`는 결제 완료, 발송, 취소를 이벤트로 알린다. 새 `notification` 모듈이 같은 트랜잭션에서 메일 내용을 DB에 저장하고, 별도 작업이 트랜잭션 밖에서 SMTP로 보낸다.

**Tech Stack:** Java 25, Spring Boot 4.2.1, MySQL 9.7. `spring-boot-starter-mail`과 로컬 메일 서버 `axllent/mailpit:v1.35.1`을 더한다.

**Spec:** `docs/superpowers/specs/2026-12-30-store-roadmap-and-phase1-design.md` 6장 "주문과 결제", "취소", "이메일", "관리자", 9장

## 결정

### 사용자가 정한 것 (2026-12-31)

| 항목 | 내용 | 고르지 않은 안 | 이유 |
|---|---|---|---|
| A. 관리자가 취소할 때의 재고 복구 | 관리자가 `restock`(복구 여부)을 반드시 고른다. 마킹 제작 중이면 `restock`이 참이어도 마킹·배지 상품은 복구하지 않는다 | 항상 자동 복구하고, 파손된 상품은 관리자가 나중에 재고 조정으로 뺀다. 입력은 적지만 설계 문서와 같다 | 자동 복구하면 조정하기 전에 파손된 상품이 다시 팔릴 수 있다. 설계의 "재고를 복구한다"에 예외가 생기므로 Task 2에서 설계 문서도 고친다 |
| B. 취소 메일의 대상 | 결제된 주문의 취소만. 고객 취소, 관리자 취소, 늦은 승인의 재고 부족, 금액 불일치 | 모든 취소. 규칙은 단순하지만 다시 주문할 때마다 이전 주문의 취소 메일이 간다 | 결제 전 취소는 고객이 직접 한 일이고 돈이 움직이지 않았다 |
| C. 메일 본문 | 일반 텍스트. 처음에는 한국어였고 1-5 ①에서 영어로 바꿈 | HTML 템플릿. 보기 좋지만 템플릿 라이브러리와 화면 작업이 필요하다 | 이 단계에서 보여줄 것은 발송의 안정성이다 |

### 이 계획에서 승인받은 결정

| 항목 | 내용 | 이유 |
|---|---|---|
| 고객 취소 | `PENDING_PAYMENT`, `PAID`, `PREPARING`. 결제 후에는 마킹이나 배지가 하나라도 있으면 거절 | 설계대로 |
| 관리자 취소 | `PAID`, `PREPARING`, `MARKING`만. 사유 필수 | 결제 대기는 10분 뒤 만료되고, 결제 확인 중에는 돈이 나갔는지 모른다 |
| 관리자가 적은 사유 | 취소 메일에 그대로 보인다. API 설명에도 밝힌다 | 산 상품이 취소된 까닭을 고객이 알아야 한다 |
| 발송 입력 | 택배사 이름과 송장번호. 발송 상태로 바꿀 때 함께 받는다 | 송장번호만으로는 어디서 조회할지 알 수 없다 |
| 되돌리기 | 상태를 이전으로 되돌리거나 송장을 고치는 기능은 만들지 않는다. 송장 수정은 2단계 배송 추적에서 다루도록 백로그에 적는다 | 설계의 상태표에 없고, 고치면 이미 보낸 메일도 다시 보내야 한다 |
| 고객 화면의 배송 정보 | 고객 주문 상세에는 상태만 보인다. 송장은 메일로 알리고, 관리자 상세에만 더한다 | 고객용 배송 추적은 2단계다 |
| 메일 발송 | 10초마다 100건까지. 실패하면 1분, 5분, 30분, 2시간, 6시간, 12시간 뒤 다시. 모두 7번 실패하면 `FAILED`로 두고 오류 로그를 남긴다 | 약 20시간의 장애까지 자동으로 회복한다 |
| 중복 메일 | 주문마다 종류별로 한 번만 저장한다. 보낸 직후 결과를 저장하기 전에 서버가 꺼지면 같은 메일이 한 번 더 갈 수 있다 | SMTP로는 정확히 한 번을 보장할 수 없다. 못 받는 것보다 두 번 받는 편이 낫다 |
| 메일 장애와 상태 확인 | 메일 상태를 `/actuator/health`에서 뺀다 | Spring Boot 기본값은 메일 서버가 꺼지면 스토어 전체를 `DOWN`으로 알린다 |
| 개인정보 | 로그에 받는 주소와 본문을 남기지 않는다. 메일 ID와 예외 종류만 남긴다 | 메일 예외 메시지에는 주소가 들어간다 |

이 문서에서 하지 않는 것: 부분 취소, 반품, 고객용 배송 추적, 그 밖의 알림은 2단계에서 한다. 결제 실패로 끝난 뒤 늦게 승인돼 환불하는 경우는 취소가 아니므로 메일을 보내지 않는다. 화면은 1-5에서 만든다.

백로그 확인: 이번 작업 때 다시 보기로 한 항목은 없다.

## Global Constraints

- 1-1~1-4 ① 계획의 Global Constraints를 그대로 따른다.
- 잠금 순서는 결제 → 장바구니 → 주문 → 재고다. **예외로 결제된 주문의 취소는 주문 → 결제 → 재고 순이다.** 주문이 `PAID` 이후면 결제는 이미 `APPROVED`로 커밋됐고, `APPROVED` 결제를 잠근 쪽은 주문을 잠그지 않으므로 교착되지 않는다.
- `PaymentResultListener`는 장바구니를 잠그기 전에 일반 조회를 하지 않는다. 하면 그 사이 바뀐 장바구니를 옛 값으로 읽는다. 이벤트는 모든 처리가 끝난 뒤 알린다.
- 잠금을 기다린 뒤 다른 트랜잭션이 방금 저장한 행을 읽어야 하면 `for update`로 조회한다. 일반 조회는 기다리기 전의 모습을 본다.
- 메일을 보내는 동안 트랜잭션이 없어야 한다. 보내는 메서드는 `Propagation.NEVER`다.
- 의존 방향은 `notification → order, member`, `order → shipping`이다. `order`는 `notification`을 모른다.
- 요청·응답 타입의 이름은 다른 컨트롤러와 겹치지 않게 짓는다. 겹치면 API 문서에서 서로 덮어쓴다.

## Review Focus

1. 고객이 취소하는 순간 관리자가 발송 처리: 한쪽만 성공하고, 발송된 주문은 환불되지 않음 (Task 2)
2. 같은 사이즈를 마킹한 것과 안 한 것이 섞인 주문을 마킹 제작 중에 취소: 마킹하지 않은 수량만 복구 (Task 2)
3. 결제하는 동안 장바구니에 더 담음: 메일을 저장해도 더 담은 수량은 남음 (Task 4)
4. 메일 서버가 연결만 받고 응답하지 않음: 5초 뒤 포기하고 다음 메일을 보냄 (Task 3)
5. 메일 저장이 실패함: 주문 상태, 환불, 재고도 함께 되돌아감 (Task 4)

## 파일 구조

`apps/internal/service/apps/api/src/main/java/com/notrevefc/store/` 아래에 둔다. `*`는 이번에 바꾸는 기존 파일이다.

```
shipping/        Shipping, ShipmentSummary                           다른 모듈에 공개
├─ application/  ShipmentService
└─ domain/       Shipment, ShipmentRepository
order/           OrderPaid, OrderShipped, OrderCancelled, OrderInfo  다른 모듈에 공개
├─ application/  OrderFulfillmentService, OrderCancelService,
│                OrderReleaseService*, OrderQueryService*, PaymentResultListener*
├─ domain/       Order*, OrderStatus*, OrderErrorCode*
└─ web/          OrderController*, OrderAdminController*
inventory/       Inventory*, StockService*, Stock*, StockChangeType*
member/          Members                                             다른 모듈에 공개
notification/
├─ application/  EmailService, EmailJob, OrderEmailListener, OrderEmailContent
├─ domain/       Email, EmailType, EmailStatus, EmailRepository
└─ mail/         EmailSender, SmtpEmailSender
```

---

### Task 1: 상품 준비부터 배송 완료까지

**브랜치:** `feature/order-fulfillment`

**Files:**
- Create: `db/migration/V19__shipment.sql`, `shipping/*`, `order/application/OrderFulfillmentService.java`
- Modify: `Order.java`, `OrderStatus.java`, `OrderErrorCode.java`, `OrderRepository.java`, `OrderPaymentService.java`, `OrderQueryService.java`, `OrderAdminController.java`, `StoreTables.java`, `docs/backlog.md`(송장 수정)
- Test: `order/OrderFulfillmentTest.java`

**Interfaces:**
- `OrderStatus`에 `PREPARING`, `MARKING`, `SHIPPED`, `DELIVERED`를 더한다. 더하는 전이는 다음이 전부다.
  - `PAID` → `PREPARING`, `CANCELLED`
  - `PREPARING` → `MARKING`, `SHIPPED`, `CANCELLED`
  - `MARKING` → `SHIPPED`, `CANCELLED`
  - `SHIPPED` → `DELIVERED`
- `boolean Order.isCustomised()`: 마킹이나 배지가 있는 항목이 하나라도 있음
- `boolean Order.canChangeTo(OrderStatus next)`: 위 전이에 더해, `PREPARING`에서 마킹 주문은 `SHIPPED`로, 그 밖의 주문은 `MARKING`으로 갈 수 없다.
- `OrderFulfillmentService`: `void prepare(long adminId, String orderNumber)`, `startMarking(동일)`, `ship(long adminId, String orderNumber, String carrier, String trackingNumber)`, `deliver(long adminId, String orderNumber)`. 이력의 사유는 `상품 준비`, `마킹 제작`, `발송`, `배송 완료`
- `Shipping`: `void ship(long orderId, String carrier, String trackingNumber)`, `void deliver(long orderId)`(둘 다 `MANDATORY`), `Optional<ShipmentSummary> find(long orderId)`
- `record ShipmentSummary(String carrier, String trackingNumber, Instant shippedAt, Instant deliveredAt)`: 배송 완료 전이면 `deliveredAt`은 `null`
- API(관리자): `POST /api/admin/orders/{orderNumber}/prepare`, `/start-marking`, `/ship` `{carrier, trackingNumber}`, `/deliver` → 204. 관리자 주문 상세에 `shipment`를 더하고, 발송 전이면 `null`
- 입력: `carrier` 1~50자, `trackingNumber`는 앞뒤 공백을 뺀 `[A-Za-z0-9-]{1,50}`
- 오류: `ORDER_STATUS_NOT_CHANGEABLE` 409 "지금 상태에서는 할 수 없는 작업입니다.", `ORDER_NOT_FOUND` 404

**테이블 `shipment`:** `id`, `order_id` 고유, `carrier varchar(50)`, `tracking_number varchar(50)`, `shipped_at`, `delivered_at null`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `마킹이_없는_주문을_배송_완료까지_처리한다` | `PAID` → `PREPARING` → `SHIPPED` → `DELIVERED`, 이력마다 관리자 ID, 상세의 `shipment`에 택배사, 송장번호, 두 시각 |
| `마킹_주문은_마킹_제작을_거쳐_발송한다` | `PREPARING`에서 발송하면 409, `MARKING`을 거치면 성공. 배지만 있는 주문도 같다 |
| `마킹이_없는_주문은_마킹_제작을_할_수_없다` | 409, 상태 그대로 |
| `허용되지_않은_상태에서는_거절한다` | 상태 10가지 × 작업 4가지 중 허용된 조합만 204, 나머지는 409이고 이력과 송장이 늘지 않음 |
| `발송을_연달아_눌러도_한_번만_처리한다` | 동시 10건 → 204 1건, 409 9건, 송장 1건 |
| `발송이_끝나기를_기다린_배송_완료도_처리한다` | 발송이 커밋되기 전에 배송 완료 시작 → `DELIVERED` (전체 리뷰에서 추가) |
| `송장을_잘못_입력하면_거절한다` | 빈 택배사, 51자, 빈 송장번호, `12 34`, `한글` → 400 |
| `배송_중인_주문에_다시_결제해도_새로_결제하지_않는다` | `PREPARING`, `MARKING`, `SHIPPED`, `DELIVERED`에 결제 요청 → 200과 현재 주문, 결제사 호출 없음 |
| `고객은_주문_상태를_바꿀_수_없다` | 네 API 모두 403. 없는 주문은 관리자에게 404 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*OrderFulfillmentTest' --tests '*OrderQueryTest'` → FAIL
- [x] **Step 3: 구현한다.** 주문 번호로 ID만 찾고 `findByIdForUpdate`로 잠근 뒤 상태와 마킹 여부를 확인한다. 허용되지 않으면 `changeStatus`의 `IllegalStateException`에 닿기 전에 `BusinessException`을 던진다.
- [x] **Step 4:** 같은 명령과 `--tests '*ModularityTest'` → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(order): 상품 준비부터 배송 완료까지 처리 추가` 후 병합

### Task 2: 결제된 주문의 취소

**브랜치:** `feature/order-cancel`

**Files:**
- Create: `order/application/OrderCancelService.java`
- Modify: `OrderReleaseService.java`, `Order.java`, `OrderItem.java`, `OrderErrorCode.java`, `OrderController.java`, `OrderAdminController.java`, `Inventory.java`, `StockService.java`, `Stock.java`, `StockChangeType.java`, 설계 문서(결정 A)
- Test: `order/OrderCancelTest.java`, `inventory/StockSaleTest.java`. `OrderQueryTest`와 `OrderPaymentTest`는 `OrderCancelService`를 쓰도록 고친다.

**Interfaces:**
- Consumes: `void Payments.refund(long orderId, String reason)`, `boolean Order.isCustomised()`
- `Order OrderCancelService.cancel(long memberId, String orderNumber)`: `OrderReleaseService.cancel`을 옮겨 넓힌다. `OrderReleaseService`에는 `expire`와 같은 패키지에서 쓰는 `release`만 남긴다.
- `void OrderCancelService.cancelByAdmin(long adminId, String orderNumber, String reason, boolean restock)`
- `void Inventory.restock(long orderId, Map<Long, Integer> quantities, String reason)`: 판매한 수량을 실재고로 되돌린다. `MANDATORY`. 이력은 `StockChangeType.RESTOCK`, 수량은 양수
- `Map<Long, Integer> Order.restockableQuantities()`: 지금 상태가 `MARKING`이면 마킹과 배지가 없는 항목만, 아니면 전부 옵션별로 합친다. 상태를 바꾸기 전에 호출한다.
- API: 고객 `POST /api/orders/{orderNumber}/cancel`은 그대로. 관리자 `POST /api/admin/orders/{orderNumber}/cancel` `{reason, restock}` → 204. `reason` 1~200자, `restock` 필수
- 오류: `CUSTOMISED_ORDER_NOT_CANCELLABLE` 409 "마킹이나 배지가 있는 주문은 결제 후 취소할 수 없습니다.", 그 밖의 상태는 기존 `ORDER_NOT_CANCELLABLE` 409

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `결제한_주문을_고객이_취소한다` | `PAID`와 `PREPARING` → `CANCELLED`, 사유 `고객 취소`, 실재고 복구와 `RESTOCK` 이력, 환불 작업 뒤 `COMPLETED`이고 금액은 배송비를 포함한 전액 |
| `마킹_주문은_결제_후_고객이_취소할_수_없다` | 마킹만, 배지만, 섞인 주문 → 409 `CUSTOMISED_ORDER_NOT_CANCELLABLE`, 환불 없음. 결제 전에는 취소됨 |
| `발송한_주문은_취소할_수_없다` | `SHIPPED`, `DELIVERED` → 고객과 관리자 모두 409 |
| `관리자가_사유를_적고_취소한다` | `PAID`, `PREPARING`, `MARKING` → 204, 이력에 관리자 ID와 사유, 환불 등록 |
| `마킹_제작_중에는_마킹한_상품을_복구하지_않는다` | 같은 옵션을 마킹 2개, 무지 1개 → 실재고 +1. 모두 마킹이면 재고 이력 없음. `PREPARING`이면 +3 |
| `복구하지_않기로_하면_재고가_그대로다` | `restock=false` → 실재고 그대로, 환불은 등록 |
| `관리자도_결제가_끝나지_않은_주문은_취소할_수_없다` | `PENDING_PAYMENT`, `PAYMENT_CONFIRMING`, `EXPIRED` → 409, 선점 유지 |
| `취소_요청이_잘못되면_거절한다` | 빈 사유, 201자, `restock` 없음 → 400. 고객이 관리자 API 호출 → 403. 다른 회원의 주문 → 404 |
| `취소와_발송이_겹치면_한쪽만_성공한다` | 20회 → `SHIPPED`면 환불과 복구 없음, `CANCELLED`면 송장 없음. 서버 오류 없음 |
| `연달아_취소해도_한_번만_환불하고_복구한다` | 동시 10건 → 200 1건, 409 9건, 환불 1건, `RESTOCK` 이력 1건 |
| `취소와_중복_결제_알림이_겹쳐도_교착되지_않는다` | 20회 → 서버 오류 없음, `CANCELLED`, 재고는 한 번만 복구 |
| `환불에_실패해도_취소는_유지된다` | 환불 5번 실패 → `CANCELLED` 그대로, 확인 목록에 `REFUND_FAILED` |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*OrderCancelTest' --tests '*StockSaleTest'` → FAIL
- [x] **Step 3: 구현한다.** 주문 잠금 → 복구할 수량 계산 → 상태 변경 → `Payments.refund` → `Inventory.restock` 순서다. 복구할 수량이 없으면 `restock`을 호출하지 않는다.
- [x] **Step 4:** 같은 명령과 `--tests 'com.notrevefc.store.order.*'` → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(order): 결제된 주문의 취소와 재고 복구 추가` 후 병합

### Task 3: 이메일 저장과 발송

**브랜치:** `feature/email`

**Files:**
- Create: `db/migration/V20__email.sql`, `notification/application/{EmailService,EmailJob}.java`, `notification/domain/*`, `notification/mail/*`
- Modify: `apps/api/build.gradle`, `application.yaml`, `application-local.yaml`, `infra/docker/compose.yaml`, `IntegrationTest.java`, `StoreTables.java`
- Test: `notification/EmailTest.java`, `notification/SmtpEmailSenderTest.java`, 테스트 최상위 패키지의 `TestEmailSender`(`TestPaymentGateway`처럼 `@Primary` 대역)

**Interfaces:**
- `void EmailService.register(long orderId, EmailType type, String recipient, String subject, String body)`: `MANDATORY`. 같은 주문과 종류가 이미 있으면 고유 제약 위반으로 트랜잭션이 되돌아간다. 상태 전이가 한 번뿐이라 정상 흐름에서는 생기지 않는다.
- `List<Long> EmailService.findIdsToSend()`, `void EmailService.send(long emailId)`(`NEVER`), `void EmailJob.run()`
- `interface EmailSender { void send(String recipient, String subject, String body); }`: 실패하면 `MailException`
- `EmailType`: `ORDER_PAID`, `ORDER_SHIPPED`, `ORDER_CANCELLED`. `EmailStatus`: `PENDING`, `SENT`, `FAILED`
- 설정:
  - `store.emails.send-cron`(기본 `*/10 * * * * *`, 테스트 `-`), `store.emails.from`(기본 `Notreve FC Store <no-reply@notrevefc.local>`)
  - `spring.mail.host`는 환경마다 정한다. `local`은 `localhost`와 포트 1025, 테스트는 `localhost`. 없으면 앱이 시작되지 않는다.
  - `spring.mail.properties`의 `mail.smtp.connectiontimeout`, `mail.smtp.timeout`, `mail.smtp.writetimeout`은 모두 5000. 기본값은 무한 대기다.
  - `management.health.mail.enabled=false`
- Compose: `mailpit` 서비스, `127.0.0.1:1025`(SMTP)와 `127.0.0.1:8025`(화면)

**테이블 `email`:** `id`, `order_id`, `type varchar(20)`, `recipient varchar(254)`, `subject varchar(200)`, `body text`, `status varchar(20)`, `attempts`, `next_attempt_at null`, `created_at`, `sent_at null`, 고유 `(order_id, type)`, 인덱스 `(status, next_attempt_at)`. `recipient` 길이는 `member.email`과 같다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `저장한_메일을_보낸다` | 작업 실행 → 대역이 받은 주소, 제목, 본문이 같고 `SENT`. 다시 실행해도 1통 |
| `되돌린_트랜잭션의_메일은_보내지_않는다` | 저장 뒤 롤백 → 0통 |
| `메일_서버가_복구되면_보낸다` | 실패 → `PENDING`, 시각을 옮기고 성공 → `SENT` |
| `실패하면_간격을_늘려_다시_시도한다` | 1분, 5분, 30분, 2시간, 6시간, 12시간. 7번째도 실패 → `FAILED`, 더 보내지 않음 |
| `같은_주문의_같은_메일은_두_번_저장할_수_없다` | 같은 주문과 종류 → 저장 실패, 종류가 다르면 저장됨 |
| `마지막_시도의_결과를_저장하지_못했으면_실패로_끝낸다` | 7번 시도한 채 남은 메일 → 보내지 않고 `FAILED` |
| `한_통이_실패해도_나머지를_보낸다` | 2통 중 첫 통 실패 → 두 번째는 `SENT` |
| `발송_작업이_겹쳐도_한_번만_보낸다` | 두 스레드 → 1통 |
| `메일을_보내는_동안_트랜잭션이_없다` | 대역 안에서 `isActualTransactionActive()`가 `false` |
| `로그에_받는_주소를_남기지_않는다` | 주소가 든 예외로 실패 → 출력에 메일 ID는 있고 주소는 없음(`OutputCaptureExtension`) |
| `메일_서버가_꺼져도_상태_확인은_정상이다` | `/actuator/health` → 200 `UP` |
| `SMTP로_한글_메일을_보낸다` (`SmtpEmailSenderTest`) | Testcontainers `GenericContainer`로 띄운 Mailpit의 `GET /api/v1/messages`에서 보낸 사람, 받는 사람, 한글 제목과 본문 확인 |
| `응답하지_않는_서버는_5초_뒤_포기한다` (`SmtpEmailSenderTest`) | 연결만 받는 `ServerSocket` → 10초 안에 `MailException` |

- [x] **Step 2:** `./gradlew :apps:api:test --tests 'com.notrevefc.store.notification.*'` → FAIL
- [x] **Step 3: 구현한다.** `RefundService.attempt`와 같은 방식이다. 메일을 잠그고 시도 횟수와 다음 시각을 저장한 뒤, 트랜잭션 밖에서 보내고, 다시 잠가 결과를 저장한다. 마지막 시도의 결과를 저장하지 못했으면 1분 뒤 더 보내지 않고 `FAILED`로 끝낸다.
- [x] **Step 4:** 같은 명령과 `--tests '*ModularityTest'` → PASS, `./gradlew build` → 성공, `docker compose -f infra/docker/compose.yaml up -d --wait` → 성공하고 http://localhost:8025 가 열림
- [x] **Step 5: 커밋** `feat(notification): 이메일 저장과 발송 추가` 후 병합

### Task 4: 주문 확정, 발송, 취소 메일

**브랜치:** `feature/order-email`

**Files:**
- Create: `order/{OrderInfo,OrderPaid,OrderShipped,OrderCancelled}.java`, `member/Members.java`, `notification/application/{OrderEmailListener,OrderEmailContent}.java`
- Modify: `Order.java`, `MemberService.java`, `PaymentResultListener.java`, `OrderFulfillmentService.java`, `OrderCancelService.java`, `docs/progress.md`
- Test: `notification/OrderEmailContentTest.java`(단위), `notification/OrderEmailTest.java`

**Interfaces:**
- Consumes: `EmailService.register(...)`
- `record OrderInfo(long orderId, String orderNumber, long memberId, List<Line> lines, int shippingFee, int totalAmount)`, `record OrderInfo.Line(String productName, String size, String markingName, Integer markingNumber, String badgeName, int quantity, int amount)`. 마킹과 배지가 없으면 `null`
- `record OrderPaid(OrderInfo order)`, `record OrderShipped(OrderInfo order, String carrier, String trackingNumber)`, `record OrderCancelled(OrderInfo order, String reason)`. `OrderCancelled`는 결제된 주문이 취소될 때만 알린다.
- `String Members.email(long memberId)`
- `OrderEmailListener`는 `@EventListener`와 `MANDATORY`로 세 이벤트를 받는다.

**문구** (1-5 ① Task 2에서 영어로 바꿈): 제목은 `[Notreve FC] Your order is confirmed (261230-7K3M9QXA)`, `… Your order has been shipped (…)`, `… Your order has been cancelled (…)`. 확정 본문은 다음과 같다. 금액은 `£124.95` 형식이다.

```
Thank you for your order.

Order number: 261230-7K3M9QXA
- 2026-27 Home Replica Shirt / M / PICKFORD 1 / Reimerp League Player / Qty 1 / £120.00
Shipping: £4.95
Total: £124.95
```

발송 본문은 첫 줄이 `Your order has been shipped.`이고, 주문 번호와 항목 뒤에 `Carrier:`와 `Tracking number:`를 적는다. 취소 본문은 첫 줄이 `Your order has been cancelled.`이고, 주문 번호와 항목 뒤에 `Reason: <사유>`와 `Your payment will be refunded in full to your original payment method.`를 적는다. 금액 불일치면 승인 금액이 총액과 다르므로 취소 메일에는 금액을 적지 않는다. 발송 메일의 항목에도 금액을 적지 않는다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `확정_메일을_만든다` 등 `OrderEmailContentTest` | 세 종류의 제목과 본문 전체. 마킹만, 배지만, 둘 다 없음. £0.05와 £1,000.00 |
| `결제가_완료되면_확정_메일을_보낸다` | 회원의 이메일로 1통. 같은 결제 알림이 10번 와도 1통 |
| `발송하면_송장번호를_알린다` | 1통, 택배사와 송장번호 |
| `결제된_주문을_취소하면_메일을_보낸다` | 고객 취소, 관리자 취소(적은 사유), 늦은 승인의 재고 부족, 금액 불일치 → 각 1통 |
| `결제하지_않은_주문은_메일을_보내지_않는다` | 결제 전 취소, 새 주문으로 대체, 만료, 결제 거절 → 0통 |
| `메일_서버가_꺼져도_주문이_완료되고_복구_후_보낸다` | 발송이 실패하는 동안 결제 → `PAID`, 복구 뒤 1통 |
| `메일을_저장하지_못하면_주문도_되돌린다` | `email`에 같은 주문과 종류를 미리 넣고 관리자 취소 → 저장 오류, 상태, 환불, 재고 그대로 |
| `결제를_반영하는_동안_더_담은_수량은_남는다` | 2개 주문, 결제 반영이 장바구니 잠금을 기다리는 동안 1개 추가 → 장바구니 1개, 메일 1통 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*OrderEmail*'` → FAIL
- [x] **Step 3: 구현한다.** 이벤트는 각 트랜잭션의 마지막에 알린다.
- [x] **Step 4:** 같은 명령과 `--tests '*ModularityTest'` → PASS, `./gradlew build` → 성공
- [x] **Step 5: 실제로 띄워 확인한다.** `docs/progress.md`의 "로컬 실행"에 Mailpit 화면 주소를 더하고, 스토어와 가짜 결제 서버를 띄워 예시 계정으로 확인한다.

| 순서 | 기대 결과 |
|---|---|
| 무지 상품 결제 → 준비 → 발송 → 배송 완료 | 확정, 발송 메일 |
| 무지 상품 결제 → 고객 취소 | 취소 메일, 환불 `COMPLETED`, 재고 복구 |
| 마킹 상품 결제 → 고객 취소 → 마킹 제작 → 관리자 취소 | 고객은 409, 관리자는 204, 마킹 상품은 복구되지 않음 |
| `tok_refund_fail`로 결제 → 취소 | `CANCELLED`, 환불은 `PENDING`으로 재시도 |
| Mailpit을 끄고 결제한 뒤 다시 켬 | 바로 `PAID`, `/actuator/health`는 `UP`, 1분쯤 뒤 메일 도착 |

- [x] **Step 6: 커밋** `feat(notification): 주문 확정, 발송, 취소 메일 추가` 후 병합하고 푸시. CI 성공 확인.
