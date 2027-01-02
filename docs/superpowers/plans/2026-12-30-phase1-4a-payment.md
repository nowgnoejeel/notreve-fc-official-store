# 1-4 ① 가짜 결제 서버, 결제, 환불 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 승인됨, 구현 완료 (2026-12-30). 실행 방식은 직접 구현(`superpowers:executing-plans`)

**Goal:** 회원이 결제 대기 주문을 테스트 카드로 결제한다. 응답 유실, 중복 알림, 늦은 승인, 금액 불일치가 생겨도 결제, 주문, 재고가 서로 맞고, 돌려줘야 할 돈은 자동으로 환불한다.

**Architecture:** 스토어와 HTTP로만 통신하는 가짜 결제 서버를 `apps/external`에 만든다. 스토어에는 `payment` 모듈을 추가한다. `order`가 `payment`를 호출하고, `payment`는 결과를 이벤트로 알린다. 결제사 호출은 트랜잭션 밖에서 하고, 결과 반영은 결제, 장바구니, 주문, 재고를 한 트랜잭션에서 처리한다.

**Tech Stack:** Java 25, Spring Boot 4.2.1, MySQL 9.7. 스토어에 Spring Boot의 RestClient 스타터를 더한다. 가짜 서버는 Spring MVC와 가상 스레드를 쓴다.

**Spec:** `docs/superpowers/specs/2026-12-30-store-roadmap-and-phase1-design.md` 6장 "주문과 결제", 7장, 9장

## 결정

### 사용자가 정한 것 (2026-12-30)

| 항목 | 내용 |
|---|---|
| 계획 분할 | 1-4를 둘로 나눈다. ① 가짜 결제 서버, 결제, 환불, 결과 조회(이 문서) ② 주문 취소, 배송 상태, 이메일 |
| 가짜 서버 기술 | Spring MVC와 가상 스레드. 스토어와 분리된 Gradle 빌드 |
| 결제 응답 | 결제사 응답을 제한 시간까지 기다리고, 넘으면 '결제 확인 중'으로 응답 |
| 결과 전달 | 같은 트랜잭션의 동기 이벤트 |

### 이 계획에서 승인받은 결정

| 항목 | 내용 | 이유 |
|---|---|---|
| 결제사 호출 제한 시간 | 연결 1초, 응답 5초 | 정상 지연(99%가 1초 이내)보다 넉넉하고, 고객이 기다릴 만한 시간이다 |
| 결과 조회 | 요청 10초 뒤부터 1분까지 10초마다, 그 뒤 30분까지 1분마다 | 유실된 응답을 빨리 확정하면서 결제사 부담을 줄인다 |
| 30분이 지난 결제 | 주문은 만료. 결제는 '결과 불명'으로 두고 24시간까지 10분마다 더 조회 | 알림까지 유실되면 고객 돈만 빠져나간 채 모르게 된다 |
| '기록 없음'의 인정 | 결제를 요청하고 1분이 지난 뒤의 조회만 결제 실패로 본다 | 요청이 아직 도착하지 않았을 수 있다 |
| 실패로 끝난 뒤의 승인 | 주문은 결제 실패로 두고 자동 환불 | 결제 실패는 끝 상태이고, 고객이 이미 다시 주문했을 수 있다 |
| 환불 시도 | 바로, 1분, 5분, 30분, 2시간 뒤로 모두 5번. 계속 실패하면 확인 목록에 올리고, 관리자가 다시 시도할 수 있다 | |
| 작업 주기 | 결과 조회와 환불 모두 10초마다. 스케줄러 스레드는 4개 | 기본값 1개면 느린 결제사 호출이 주문 만료를 막는다 |
| 결제 버튼 중복 | 결제 확인 중이거나 완료된 주문에 다시 결제를 요청하면 새로 결제하지 않고 200으로 현재 주문을 돌려준다 | |
| 거절 응답 | 오류가 아니라 200과 `status=PAYMENT_FAILED` | 요청은 정상 처리됐고 결과가 거절이다 |
| 장바구니 비우기 | `order_item`에 장바구니 항목 ID를 저장한다. 결제가 완료되면 그 항목에서 주문한 수량만 뺀다 | 결제하는 동안 더 담은 상품이 사라지지 않게 한다 |
| 알림 서명 | `시각.본문`의 HMAC-SHA256. 5분이 지난 서명은 거절 | 위조와 옛 알림의 재전송을 막는다 |
| 카드 토큰 | 저장하거나 로그에 남기지 않는다 | |
| 추가 테스트 카드 | 설계의 5가지 상황에 '금액 불일치'와 '결과 불명 뒤 늦은 승인'을 더한다 | 확인 목록과 늦은 승인을 화면에서 시연하려면 필요하다 |
| 확인 목록 | 결과 불명, 금액 불일치, 환불 실패. 문제가 풀리면 자동으로 닫고, 관리자가 메모를 남겨 닫을 수도 있다 | |
| 테스트 방식 | 스토어 흐름은 조작할 수 있는 `PaymentGateway` 대역으로, HTTP 호출은 JDK `HttpServer`로 검증한다. 두 서버를 함께 띄운 확인은 마지막에 직접 한다 | 새 테스트 라이브러리가 필요 없다 |

이 문서에서 하지 않는 것: 결제 완료 주문의 취소, 배송, 이메일은 ②에서 한다. 늦은 승인으로 취소된 고객의 메일도 ②에서 연결한다. 가짜 서버의 컨테이너 이미지와 지표 공개는 1-5에서 한다.

## Global Constraints

- 1-1~1-3 계획의 Global Constraints를 그대로 따른다.
- **잠금 순서는 결제 → 장바구니 → 주문 → 재고다.** 1-3의 순서 앞에 결제가 붙는다. 결제를 새로 만들 때만 주문을 잠근 채 `payment` 행을 추가한다. 아직 아무도 볼 수 없는 행이라 교착되지 않는다.
- 결과를 반영하는 트랜잭션의 첫 문장은 결제 행을 기본 키로 잠그는 `for update`다. 그 전에 일반 조회를 하면 장바구니를 옛 값으로 읽는다. 결제 ID는 트랜잭션 밖에서 찾고, 회원 ID는 이벤트로 받는다.
- 트랜잭션 안에서 결제사를 호출하지 않는다. 호출하는 메서드는 `Propagation.NEVER`다.
- 결과를 모르는 것(시간 초과, 연결 실패, 200과 404가 아닌 응답)을 실패로 처리하지 않는다.
- 두 서버는 코드를 공유하지 않는다. 약속은 Task 1의 API뿐이다.
- 스토어 명령은 `apps/internal/service`에서, 가짜 서버 명령은 `apps/external/payment-gateway`에서 실행한다.

## Review Focus

1. 결제 버튼을 연달아 누름: 결제는 한 번, 모든 응답이 200 (Task 3)
2. 결제하는 동안 장바구니에 같은 상품을 더 담음: 더 담은 수량은 남음 (Task 3)
3. 주문 반영이 실패함(재고 행 손상): 결제 기록도 되돌아가고, 다음 조회 때 확정 (Task 4)
4. 알림이 결제 응답보다 먼저 도착: 한 번만 반영되고 고객 응답은 결제 완료 (Task 4)
5. 환불은 됐는데 응답이 유실됨: 다시 시도해도 두 번 환불되지 않음 (Task 1, 5)

## 파일 구조

`*`는 이번에 바꾸는 기존 파일이다.

```
apps/external/payment-gateway/        독립 Gradle 빌드 (wrapper 포함)
└─ src/main/java/com/fakepay/
   PaymentGatewayApplication, PaymentController, PaymentStore, Payment,
   TestCard, ResponseDelay, NotificationSender, FakePayProperties

apps/internal/service/apps/api/src/main/java/com/notrevefc/store/
payment/     Payments, PaymentApproved, PaymentRejected,             다른 모듈에 공개
             PaymentAmountMismatched, PaymentUnresolved, PaymentSummary
├─ application/  PaymentService, PaymentCheckJob, RefundService, RefundJob, PaymentReviewService
├─ domain/       Payment, PaymentStatus, Refund, RefundStatus, PaymentReview, PaymentReviewType, PaymentErrorCode, 리포지토리
├─ gateway/      PaymentGateway, GatewayResult, HttpPaymentGateway, PaymentApi, PaymentGatewayConfig
└─ web/          PaymentNotificationController, NotificationSignature, PaymentReviewAdminController
order/
├─ application/  OrderPaymentService, PaymentResultListener
├─ domain/       Order*, OrderItem*, OrderStatus*, OrderErrorCode*
└─ web/          OrderController*, OrderAdminController*
inventory/   Inventory*, StockService*, Stock*, StockChangeType*
cart/        Cart*, CartService*
member/security/SecurityConfig*
```

---

### Task 1: 가짜 결제 서버

**브랜치:** `feature/fake-payment-gateway`

**Files:**
- Create: `apps/external/payment-gateway/`(위 구조, `build.gradle`, `settings.gradle`, wrapper, `application.yaml`)
- Modify: `.github/workflows/ci.yml`(별도 작업으로 `./gradlew build`)
- Test: `src/test/java/com/fakepay/PaymentGatewayTest.java`, `ResponseDelayTest.java`

**Interfaces (스토어와의 약속):**
- `POST /payments` `{reference, amount, currency: "GBP", cardToken}` → 200 `{reference, status, amount, refundedAmount}`. `status`는 `PROCESSING`, `APPROVED`, `DECLINED`. 같은 `reference`를 다시 보내면 새로 결제하지 않고 처음 결과를 준다. 처음 결제가 아직 처리 중이면 `PROCESSING`이다.
- `GET /payments/{reference}` → 200 같은 형식, 없으면 404
- `POST /payments/{reference}/refunds` `{refundReference, amount}` → 200 `{refundReference, status: "REFUNDED", amount}`. 같은 `refundReference`는 한 번만 환불한다. 환불 실패 카드는 502, 승인되지 않았거나 남은 금액보다 많으면 409
- 알림: `POST {notification-url}` `{reference, status, amount}`, 헤더 `Fakepay-Signature: t=<epoch 초>,v1=<hex>`. 서명 대상은 `<t>.<본문>`. 2xx가 아니면 1초, 5초, 30초 뒤에 새로 서명해 다시 보낸다.
- 설정 `fakepay.*`(괄호는 기본값): `notification-url`(`http://localhost:8080/api/payments/notifications`), `notification-secret`(로컬용 값), `delay.median`(200ms), `delay.p99`(1s), `delay.max`(3s), `lost-response-hold`(30s), `late-approval-after`(35m). 포트 9090, `127.0.0.1`에만 연다.

| 카드 토큰 | 동작 |
|---|---|
| `tok_approve` | 승인, 알림 1번 |
| `tok_decline`, 모르는 토큰 | 거절, 알림 1번 |
| `tok_response_lost` | 승인을 기록하고 응답을 30초 붙잡는다. 알림도 보내지 않아 조회로만 알 수 있다 |
| `tok_duplicate_notification` | 승인, 같은 알림을 동시에 3번 |
| `tok_refund_fail` | 승인, 환불은 항상 실패 |
| `tok_amount_mismatch` | 요청보다 100펜스 많게 승인 |
| `tok_late_approval` | 응답을 30초 붙잡고 `PROCESSING`으로 있다가 35분 뒤 승인하고 알림 |

- [x] **Step 1: 실패하는 테스트를 작성한다.** 알림은 JDK `HttpServer`로 받는다. 시간 설정은 짧게 바꾼다.

| 테스트 | 확인 |
|---|---|
| `승인하고_거절한다` | 토큰별 `status`, 조회 결과가 같음, 없는 `reference`는 404 |
| `같은_결제를_다시_요청하면_처음_결과를_준다` | 동시 20건 → 결제 1건, 알림 1번 |
| `응답이_유실돼도_조회하면_승인되어_있다` | 응답이 오기 전에 조회 → `APPROVED`, 알림 0번 |
| `늦게_승인한다` | 처음에는 `PROCESSING`, 설정한 시간 뒤 `APPROVED`와 알림 |
| `금액이_다르게_승인한다` | 요청 12495 → `amount=12595` |
| `알림에_서명한다` | 받은 본문으로 계산한 HMAC과 같음. 중복 카드는 3번 |
| `알림이_실패하면_다시_보낸다` | 첫 응답 500 → 두 번째 알림이 옴 |
| `환불은_한_번만_한다` | 같은 `refundReference` 동시 10건 → `refundedAmount`는 한 번 값. 실패 카드 502, 금액 초과 409 |
| `환불할_수_없는_결제는_거절한다` | 거절된 결제 409, 없는 결제 404, 환불 실패 카드 502 |
| `잘못된_요청은_거절한다` | 빈 본문, 빈 번호, 금액 0, GBP가 아닌 통화 → 400 |
| `지연이_스레드를_점유하지_않는다` | 지연 3초 고정, 동시 1,000건 → 모두 200, 10초 안에 끝남. 1초로는 스레드 200개를 점유해도 5초에 끝나 구분할 수 없다 |
| `지연은_설정한_분포를_따른다` | 시드를 고정한 10만 개의 중앙값과 p99가 설정의 ±5%, 최댓값은 `delay.max` 이하 |

- [x] **Step 2:** `./gradlew test` → FAIL
- [x] **Step 3: 구현한다.** `spring.threads.virtual.enabled=true`, `spring.main.keep-alive=true`. 기록은 `ConcurrentHashMap`에 두고 같은 결제의 변경은 `compute`로 처리한다. 지연은 로그 정규분포이고 `sigma = ln(p99 / median) / 2.326`이다. 잠금을 쥔 채 지연하지 않는다.
- [x] **Step 4:** `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(external): 가짜 결제 서버 추가` 후 병합하고 푸시. CI의 두 작업이 모두 성공하는지 확인.

### Task 2: 판매 확정과 주문한 항목 빼기

**브랜치:** `feature/stock-sale`

**Files:**
- Modify: `Inventory.java`, `StockService.java`, `Stock.java`, `StockChangeType.java`, `Cart.java`, `CartService.java`
- Test: `inventory/StockSaleTest.java`, `cart/CartTest.java`

**Interfaces (모두 `Propagation.MANDATORY`):**
- `void Inventory.sell(long orderId, Map<Long, Integer> quantities)`: 선점한 수량을 판매로 확정한다. 실재고와 선점을 함께 줄인다.
- `boolean Inventory.sellIfAvailable(long orderId, Map<Long, Integer> quantities)`: 선점이 풀린 주문을 다시 선점해 바로 판매한다. 하나라도 부족하면 아무것도 바꾸지 않고 `false`. `reserve`의 예외를 잡아 쓰면 트랜잭션이 롤백 전용이 되므로 따로 둔다.
- `void Cart.removeOrdered(long memberId, Map<Long, Integer> quantities)`: 장바구니를 잠그고 항목 ID별 수량을 뺀다. 남는 수량이 없으면 지우고, 이미 지워진 항목은 넘어간다.
- `StockChangeType.SALE`: 수량은 음수, 사유 `결제 완료`. `onHandAfter`와 `reservedAfter`가 모두 줄어든다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `판매하면_실재고와_선점이_함께_줄어든다` | (5, 2)에서 2 판매 → (3, 0), `SALE` 이력 −2 |
| `선점한_것보다_많이_팔_수_없다` | `IllegalStateException`, 재고 그대로 |
| `선점이_풀린_뒤에도_재고가_있으면_판다` | (3, 0)에서 2 → `true`, (1, 0), 이력은 `RESERVATION`, `SALE` |
| `다시_팔_재고가_부족하면_아무것도_바꾸지_않는다` | 옵션 2개 중 1개 부족 → `false`, 이력 없음, 같은 트랜잭션의 다른 변경은 커밋됨 |
| `주문한_수량만_장바구니에서_뺀다` | 3개 중 2개 → 1개 남음. 2개 중 2개 → 지워짐. 없는 항목과 다른 회원의 항목은 그대로 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*StockSaleTest' --tests '*CartTest'` → FAIL
- [x] **Step 3:** 구현한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(inventory): 판매 확정 추가`, `feat(cart): 주문한 항목 빼기 추가` 후 병합

### Task 3: 결제 요청과 승인

**브랜치:** `feature/payment`

**Files:**
- Create: `db/migration/V16__payment.sql`, `payment/`의 `Payments`, `PaymentApproved`, `PaymentRejected`, `PaymentService`, `Payment`, `PaymentStatus`, `PaymentRepository`, `gateway/*`, `order/application/{OrderPaymentService,PaymentResultListener}.java`
- Modify: `Order.java`, `OrderItem.java`, `OrderStatus.java`, `OrderErrorCode.java`, `OrderService.java`, `OrderController.java`, `application.yaml`, `application-local.yaml`, `apps/api/build.gradle`, `IntegrationTest.java`, `StoreTables.java`
- Test: `payment/HttpPaymentGatewayTest.java`, `order/OrderPaymentTest.java`, 테스트 최상위 패키지의 `TestPaymentGateway`

**Interfaces:**
- Produces (`payment`):
  - `long Payments.request(long orderId, long memberId, int amount)`: 결제 기록을 만든다. `MANDATORY`
  - `void Payments.approve(long paymentId, String cardToken)`: 결제사를 호출하고 결과를 반영한다. 결과를 모르거나 반영에 실패하면 로그만 남기고 정상 종료한다. `NEVER`
  - `record PaymentApproved(long orderId, long memberId)`, `record PaymentRejected(long orderId, String reason)`
  - `interface PaymentGateway`: `GatewayResult approve(String reference, int amount, String cardToken)`, `GatewayResult find(String reference)`
  - `sealed interface GatewayResult`: `Approved(int amount)`, `Declined()`, `NotFound()`, `Unknown()`
  - `void PaymentService.apply(long paymentId, GatewayResult result)`: 결제를 잠그고 이미 확정됐으면 아무것도 하지 않는다. 모든 결과는 이 메서드로만 반영한다.
- 주문 상태: `PAYMENT_CONFIRMING`, `PAID`, `PAYMENT_FAILED`를 더한다. 전이는 다음이 전부다.
  - `PENDING_PAYMENT` → `PAYMENT_CONFIRMING`, `CANCELLED`, `EXPIRED`
  - `PAYMENT_CONFIRMING` → `PAID`, `PAYMENT_FAILED`, `CANCELLED`, `EXPIRED`
  - `EXPIRED` → `PAID`, `CANCELLED`
- API: `POST /api/orders/{orderNumber}/payment` `{cardToken}` → 200, 주문 상세. `cardToken`은 `tok_[a-z_]{1,40}`, 아니면 400
- 오류: `ORDER_NOT_PAYABLE` 409(취소, 만료, 실패한 주문과 결제 시간이 지난 주문), `ORDER_NOT_FOUND` 404
- 설정: `spring.http.serviceclient.payment.{base-url,connect-timeout,read-timeout}`. 주소는 `local`에만 둔다.

**테이블**
- `payment`: `id`, `order_id` 고유, `member_id`, `reference varchar(36)` 고유(UUID), `amount`, `status varchar(20)`(`REQUESTED`, `APPROVED`, `DECLINED`, `FAILED`, `UNKNOWN`), `approved_amount null`, `requested_at`, `resolved_at null`, `next_check_at null`, 인덱스 `(next_check_at)`
- `order_item`에 `cart_item_id bigint null` 추가. 기존 주문은 비어 있다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `결제사_응답을_결과로_바꾼다` 등 `HttpPaymentGatewayTest` | 승인, 거절 → 각 결과. 404는 조회할 때만 `NotFound`이고 승인 요청에서는 `Unknown`. `PROCESSING`, 모르는 상태, 금액 없음, 400, 500, 깨진 본문, 응답 시간 초과, 연결 거부, 연결 끊김 → `Unknown` |
| `승인되면_주문을_확정한다` | 200 `PAID`, 재고 (5, 2) → (3, 0), 장바구니 비움, 이력 `PAYMENT_CONFIRMING` → `PAID` |
| `거절되면_선점을_풀고_장바구니는_남긴다` | 200 `PAYMENT_FAILED`, 사유 `결제 거절`, `reserved=0`, 장바구니 그대로, 다시 주문 가능 |
| `결과를_모르면_확인_중으로_남긴다` | 200 `PAYMENT_CONFIRMING`, 10분이 지나 만료 작업을 실행해도 선점 유지 |
| `반영에_실패하면_확인_중으로_남긴다` | 금액 불일치, 예상하지 못한 오류, 재고 행 손상 → 200 `PAYMENT_CONFIRMING`, 결제 `REQUESTED`, 장바구니와 실재고 그대로 |
| `연달아_결제해도_한_번만_요청한다` | 동시 10건 → 모두 200, 결제사 호출 1번, 결제 1건 |
| `결제하는_동안_더_담은_수량은_남는다` | 2개 주문, 승인 직전에 1개 추가 → 장바구니 1개 |
| `결제할_수_없는_주문은_거절한다` | 취소, 만료, 결제 실패, 만료 작업 전이지만 10분이 지남 → 409, 결제사 호출 없음 |
| `다른_회원의_주문은_결제할_수_없다` | 404 |
| `만료와_결제가_겹쳐도_재고가_맞는다` | 만료 직전 주문에 결제와 만료를 동시에, 20회 → `PAID`이면 실재고만 줄고, `EXPIRED`이면 409이고 결제사 호출 없음 |
| `결제_확인_중에는_취소할_수_없다` | 409 `ORDER_NOT_CANCELLABLE` |
| `결제사를_호출하는_동안_트랜잭션이_없다` | 대역 안에서 `isActualTransactionActive()`가 `false` |
| `카드_토큰을_저장하지_않는다` | 형식이 틀리면 400. `payment`의 모든 칸에 토큰이 없음 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*PaymentGatewayTest' --tests '*OrderPaymentTest'` → FAIL
- [x] **Step 3: 구현한다.** 순서는 다음과 같다.
  1. 트랜잭션: 주문을 잠그고 상태와 만료 시각을 확인해 `PAYMENT_CONFIRMING`으로 바꾸고 `Payments.request`를 호출한다.
  2. 트랜잭션 밖: `Payments.approve`
  3. `PaymentService.apply`의 트랜잭션: 결제 잠금 → 이벤트 → `PaymentResultListener`(`@EventListener`)가 장바구니, 주문, 재고 순으로 처리한다.
  4. 주문을 다시 조회해 응답한다.

  승인 금액이 다르면 Task 5 전까지는 예외로 되돌려 확인 중으로 남긴다.
- [x] **Step 4:** 같은 명령 → PASS, `--tests '*ModularityTest'` → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(payment): 결제 요청과 승인 추가` 후 병합

### Task 4: 결제 알림과 결과 조회

**브랜치:** `feature/payment-result`

**Files:**
- Create: `payment/PaymentUnresolved.java`, `payment/application/PaymentCheckJob.java`, `payment/web/{PaymentNotificationController,NotificationSignature}.java`, `payment/domain/PaymentErrorCode.java`
- Modify: `PaymentService.java`, `Payment.java`, `PaymentRepository.java`, `PaymentResultListener.java`, `SecurityConfig.java`, `application.yaml`, `application-local.yaml`, `IntegrationTest.java`
- Test: `payment/NotificationSignatureTest.java`(단위), `payment/PaymentResultTest.java`

**Interfaces:**
- API: `POST /api/payments/notifications` → 204. 로그인과 CSRF 토큰 없이 받는다. 이미 처리한 알림도 204
- 오류: `INVALID_SIGNATURE` 401, `PAYMENT_NOT_FOUND` 404
- `void NotificationSignature.verify(String header, byte[] body, Instant now)`: 원본 바이트로 계산하고 `MessageDigest.isEqual`로 비교한다.
- `record PaymentUnresolved(long orderId)`: 30분이 지나 결과를 모름. 주문은 `EXPIRED`, 사유 `결제 결과 확인 시간 초과`
- `void PaymentCheckJob.run()`. 설정 `store.payments.check-cron`(기본 `*/10 * * * * *`, 테스트 `-`), `store.payments.notification-secret`(기본값 없음. 없으면 앱이 시작되지 않는다), `spring.task.scheduling.pool.size=4`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `서명을_검증한다` | 정상 통과. 다른 비밀 값, 바뀐 본문, 5분 1초 전 시각, 빈 헤더, 깨진 형식 → 401, 주문 그대로 |
| `알림으로_주문을_확정한다` | 확인 중 + 승인 알림 → `PAID`. 거절 알림 → `PAYMENT_FAILED` |
| `같은_알림이_여러_번_와도_한_번만_처리한다` | 동시 10건 → 모두 204, `SALE` 이력 1건 |
| `알림이_응답보다_먼저_와도_한_번만_처리한다` | 대역이 반환하기 전에 알림 처리 → 고객 응답 `PAID`, `SALE` 이력 1건 |
| `결과가_아닌_알림은_무시한다`, `해석할_수_없는_알림은_400이다` | `PROCESSING` → 204, 확인 중 그대로. 서명은 맞지만 깨진 본문 → 400 |
| `모르는_결제의_알림은_404다` | 404 `PAYMENT_NOT_FOUND` |
| `응답이_유실돼도_조회해서_확정한다` | `Unknown` 뒤 조회 작업 → `PAID` |
| `정한_간격으로_조회한다` | 요청 9초 뒤 0번, 10초 뒤 1번. 1분까지 10초, 이후 1분 간격 |
| `기록이_없으면_1분_뒤부터_실패로_본다` | 50초의 `NotFound` → 확인 중, 60초 → `PAYMENT_FAILED`, 사유 `결제 기록 없음`, 선점 해제 |
| `요청하고_30분이_지나면_만료시킨다` | 29분 59초 → 선점 유지. 30분 → 결제 `UNKNOWN`, 주문 `EXPIRED`, 선점 해제 |
| `주문_반영이_실패하면_결제도_되돌리고_다시_확정한다` | 선점 수량을 0으로 망가뜨림 → 결제 `REQUESTED`, 고친 뒤 조회 작업 → `PAID` |
| `한_건이_실패해도_나머지를_확정한다` | 망가진 주문 1건 + 정상 1건 → 정상 주문은 `PAID` |
| `만료와_거절이_겹쳐도_재고가_맞는다` | 30분이 지난 결제에 만료 작업과 거절 알림을 동시에, 20회 → 서버 오류 없음, 선점은 한 번만 풀림 |
| `만료와_승인이_겹쳐도_재고가_맞는다` (2027-01-02 추가) | 만료 작업과 승인 알림의 시작을 어긋나게 해 40회 → 어느 쪽이 먼저여도 `PAID`, 판매는 한 번만 기록됨 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests 'com.notrevefc.store.payment.*'` → FAIL
- [x] **Step 3: 구현한다.** 작업은 먼저 30분이 지난 결제를 DB만으로 끝내고, 그다음 `next_check_at`이 지난 결제를 오래된 순으로 100건까지 조회한다. 결제마다 트랜잭션을 나눈다. 조회는 여러 서버가 겹쳐 실행해도 안전하다. 결제사가 느리거나 반영에 실패해도 다른 결제가 밀리지 않도록, 다음 조회 시각은 조회하기 전에 저장한다. 시간 테스트는 `requested_at`과 `next_check_at`을 옮겨 확인한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(payment): 결제 알림과 결과 조회 추가` 후 병합

### Task 5: 자동 환불과 늦은 승인

**브랜치:** `feature/payment-refund`

**Files:**
- Create: `db/migration/V17__payment_refund.sql`, `payment/PaymentAmountMismatched.java`, `payment/application/{RefundService,RefundJob}.java`, `payment/domain/{Refund,RefundStatus,RefundRepository}.java`
- Modify: `Payments.java`, `PaymentGateway.java`, `HttpPaymentGateway.java`, `PaymentApi.java`, `PaymentService.java`, `PaymentCheckJob.java`, `PaymentResultListener.java`, `application.yaml`, `IntegrationTest.java`, `StoreTables.java`, `TestPaymentGateway`
- Test: `payment/RefundTest.java`, `payment/LateApprovalTest.java`, `payment/HttpPaymentGatewayTest.java`(환불 요청). 금액 불일치와 늦은 거절의 결과가 바뀌어 `OrderPaymentTest`, `PaymentResultTest`도 고친다.

**Interfaces:**
- `void Payments.refund(long orderId, String reason)`: 승인된 금액 전액의 환불을 등록한다. 이미 있으면 그대로 둔다. `MANDATORY`. ②의 주문 취소도 이 메서드를 쓴다.
- `boolean PaymentGateway.refund(String reference, String refundReference, int amount)`: 200만 `true`, 나머지는 `false`
- `record PaymentAmountMismatched(long orderId, long memberId)`: 주문은 `CANCELLED`, 사유 `승인 금액 불일치`. 선점이 남아 있으면 푼다.
- `void RefundJob.run()`. 설정 `store.payments.refund-cron`(기본 `*/10 * * * * *`, 테스트 `-`)

**테이블 `payment_refund`:** `id`, `payment_id` 고유(FK), `reference varchar(36)` 고유, `amount`, `reason varchar(200)`, `status varchar(20)`(`PENDING`, `COMPLETED`, `FAILED`), `attempts`, `next_attempt_at null`, `created_at`, `completed_at null`, 인덱스 `(status, next_attempt_at)`

**승인이 도착했을 때의 처리**

| 결제 상태 | 금액 | 처리 |
|---|---|---|
| `REQUESTED` | 같음 | 주문 `PAID` |
| `UNKNOWN`(주문 `EXPIRED`) | 같음 | `sellIfAvailable`이 `true`면 `PAID`, `false`면 `CANCELLED`(사유 `재고 부족`)와 환불 |
| `REQUESTED`, `UNKNOWN` | 다름 | 주문 `CANCELLED`, 승인된 금액 환불 |
| `FAILED` | 무관 | 주문은 그대로 `PAYMENT_FAILED`, 승인된 금액 환불 |
| `APPROVED`, `DECLINED` | 무관 | 아무것도 하지 않음 |

`UNKNOWN`에 거절이나 기록 없음이 도착하면 결제만 `DECLINED`나 `FAILED`로 바꾸고 주문은 `EXPIRED`로 둔다.

결과 불명의 조회는 요청 40분 뒤에 시작해 23시간 50분 뒤가 마지막이다. 마지막 환불 시도 중에 서버가 꺼져 결과를 저장하지 못했으면, 1분 뒤 더 요청하지 않고 `FAILED`로 끝낸다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `만료된_뒤_승인되면_재고가_있을_때_확정한다` | `EXPIRED` → `PAID`, 실재고 감소, 주문한 항목이 장바구니에서 빠짐 |
| `만료된_뒤_승인됐는데_재고가_없으면_환불한다` | 다른 회원이 산 뒤 승인 → `CANCELLED`, 환불 `COMPLETED`, 재고 그대로 |
| `남은_재고_1개에_늦은_승인과_새_주문이_겹친다` | 20회 → 한쪽만 재고를 얻고, 실재고와 선점은 음수가 아니며, 못 얻은 결제는 환불 |
| `금액이_다르면_취소하고_환불한다` | 100 많게, 100 적게 → `CANCELLED`, `reserved=0`, 환불 금액은 승인 금액 |
| `실패로_끝난_뒤_승인되면_환불한다` | 주문은 `PAYMENT_FAILED`, 재고 그대로, 환불 1건 |
| `결과를_모르는_결제는_24시간까지_조회한다` | 10분 간격, 24시간이 지나면 조회하지 않음. 이후의 알림은 처리 |
| `환불에_실패하면_간격을_늘려_다시_시도한다` | 1분, 5분, 30분, 2시간. 5번째도 실패 → `FAILED`, 더 시도하지 않음 |
| `환불_응답이_유실되면_같은_번호로_다시_요청한다` | 두 요청의 `refundReference`가 같음, `COMPLETED` |
| `환불_작업이_겹쳐도_한_번만_완료한다` | 두 스레드 → `COMPLETED` 1건, 서버 오류 없음 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*RefundTest' --tests '*LateApprovalTest'` → FAIL
- [x] **Step 3: 구현한다.** 환불 등록은 결과 반영과 같은 트랜잭션에서 하고, 호출은 `RefundJob`이 트랜잭션 밖에서 한다. 결과는 환불 행을 잠그고 `PENDING`일 때만 반영한다. 금액 비교는 `payment`가 한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(payment): 자동 환불과 늦은 승인 처리 추가` 후 병합

### Task 6: 관리자 확인 목록

**브랜치:** `feature/payment-review`

**Files:**
- Create: `db/migration/V18__payment_review.sql`, `payment/PaymentSummary.java`, `payment/application/PaymentReviewService.java`, `payment/domain/{PaymentReview,PaymentReviewType,PaymentReviewRepository}.java`, `payment/web/PaymentReviewAdminController.java`
- Modify: `Payments.java`, `PaymentService.java`, `RefundService.java`, `PaymentErrorCode.java`, `OrderAdminController.java`, `OrderQueryService.java`, `StoreTables.java`, `docs/progress.md`
- Test: `payment/PaymentReviewTest.java`, `order/OrderQueryTest.java`

**Interfaces:**
- `GET /api/admin/payment-reviews?resolved=&page=&pageSize=` → `{items: [{id, type, orderId, amount, approvedAmount, refundStatus, createdAt, resolvedAt, resolvedBy, note}], page, pageSize, totalCount}`. `resolved` 기본값은 `false`, 최신순
- `POST /api/admin/payment-reviews/{id}/resolve` `{note}` → 204. 메모는 1~200자
- `POST /api/admin/payment-reviews/{id}/retry-refund` → 204. 환불을 `PENDING`으로 되돌리고 시도 횟수를 0으로 한다.
- 오류: `PAYMENT_REVIEW_NOT_FOUND` 404, `PAYMENT_REVIEW_ALREADY_RESOLVED` 409, `REFUND_NOT_RETRYABLE` 409(`FAILED`가 아님)
- `Optional<PaymentSummary> Payments.find(long orderId)`: `record PaymentSummary(String status, int amount, Integer approvedAmount, Instant requestedAt, String refundStatus, Integer refundAmount, String refundReason)`. 관리자 주문 상세에 `payment`로 더하고, 결제한 적이 없으면 `null`

`payment`는 주문 번호를 모른다. 목록에는 `orderId`를 주고, 관리자 주문 목록에 `orderId` 응답 항목과 `orderId=` 조건을 더해 연결한다.

**테이블 `payment_review`:** `id`, `payment_id`(FK), `type varchar(20)`(`RESULT_UNKNOWN`, `AMOUNT_MISMATCH`, `REFUND_FAILED`), `created_at`, `resolved_at null`, `resolved_by null`(시스템이 닫으면 비움), `note varchar(200) null`, 고유 `(payment_id, type)`, 인덱스 `(resolved_at, id)`. 닫힌 항목과 같은 문제가 다시 생기면 그 항목을 다시 연다.

| 종류 | 올릴 때 | 자동으로 닫을 때 |
|---|---|---|
| `RESULT_UNKNOWN` | 30분이 지나 결과 불명이 됨 | 승인, 거절, 기록 없음으로 정해짐 |
| `AMOUNT_MISMATCH` | 요청과 다른 금액으로 승인됨. 실패로 끝난 결제의 늦은 승인도 같다 | 없음. 환불해도 까닭을 확인해야 하므로 관리자만 닫는다 |
| `REFUND_FAILED` | 환불을 5번 실패함 | 다시 시도해 환불됨 |

관리자가 이미 닫은 항목은 나중에 문제가 풀려도 기록을 바꾸지 않는다. 장바구니를 옛 값으로 읽지 않도록 확인 항목은 결과 이벤트를 알린 뒤에 조회한다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `확인이_필요한_결제를_올린다` | 30분 초과, 금액 불일치, 환불 5번 실패 → 종류별 1건 |
| `문제가_풀리면_자동으로_닫는다` | 결과 불명 뒤 늦은 승인, 환불 재시도 성공 → `resolvedAt` 있음, `resolvedBy`는 `null` |
| `관리자가_메모를_남기고_닫는다` | 204, 관리자 ID와 메모. 다시 닫으면 409, 빈 메모는 400 |
| `환불을_다시_시도한다` | 재시도 → 환불 작업 → `COMPLETED`. 이미 끝난 환불은 409. 또 5번 실패하면 같은 항목이 다시 열림 |
| `관리자_주문_상세에_결제와_환불이_보인다` | 결제 전 `null`, 승인, 환불 완료 |
| `고객은_확인_목록을_볼_수_없다` | 403 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*PaymentReviewTest' --tests '*OrderQueryTest'` → FAIL
- [x] **Step 3:** 구현한다. 올리고 닫는 일은 결제나 환불의 상태를 바꾸는 트랜잭션에서 함께 한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 두 서버를 함께 띄워 확인한다.** `docs/progress.md`의 "로컬 실행"에 가짜 서버 명령을 더하고, 예시 고객으로 카드 7종을 결제한다. `tok_late_approval`은 `--fakepay.late-approval-after=2m`으로 띄우고 결제의 `requested_at`을 30분 앞당겨 확인한다. 결제 확인 중에 스토어를 껐다 켜도 확정되는지 본다.

| 카드 | 기대 결과 |
|---|---|
| `tok_approve`, `tok_duplicate_notification`, `tok_refund_fail` | `PAID`, `SALE` 이력 1건 |
| `tok_decline` | `PAYMENT_FAILED` |
| `tok_response_lost` | 5초 뒤 `PAYMENT_CONFIRMING`, 약 20초 안에 `PAID` |
| `tok_amount_mismatch` | `CANCELLED`, 환불 완료, 확인 목록 1건 |
| `tok_late_approval` | `EXPIRED`와 확인 목록 1건, 이후 `PAID`와 자동 닫힘 |

- [x] **Step 6: 커밋** `feat(payment): 관리자 확인 목록 추가` 후 병합하고 푸시. CI 성공 확인.
