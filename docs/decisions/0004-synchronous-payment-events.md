# 0004. 결제 결과를 전달하는 동기 이벤트

- 결정일: 2026-12-30

## 상황

결제 결과가 정해지면 주문 상태, 재고, 장바구니도 함께 바뀌어야 한다. 결제만 승인으로 저장되고 주문이 그대로 남으면 안 된다.

그런데 `order`가 이미 `payment`를 호출한다. `payment`가 `order`를 다시 호출하면 [금지한 순환 의존](0001-modular-monolith.md)이 된다.

## 선택지

| 방법 | 장점 | 단점 |
|---|---|---|
| `payment`가 `order`를 직접 호출 | 흐름이 코드에 바로 보인다 | 모듈이 서로를 참조한다 |
| 커밋한 뒤 이벤트로 전달 | 주문 반영이 결제 저장을 막지 않는다 | 결제만 저장되고 주문은 바뀌지 않은 순간이 생긴다. 전달에 실패했을 때 다시 처리하는 장치가 필요하다 |
| **같은 트랜잭션에서 동기 이벤트로 전달** | 순환 없이 함께 저장되거나 함께 되돌아간다 | 주문 반영이 실패하면 결제 결과도 저장되지 않는다 |

## 결정과 이유

같은 트랜잭션의 동기 이벤트를 선택했다. 모듈의 의존 방향을 한쪽으로 유지하면서 결제, 주문, 재고가 서로 맞게 한다.

- `payment`는 승인, 거절, 금액 불일치, 결과 불명을 이벤트로 알린다. 누가 받는지는 모른다.
- `order`의 `PaymentResultListener`가 `@EventListener`로 받아 장바구니, 주문, 재고 순서로 반영한다. `Propagation.MANDATORY`를 지정해 결제를 잠근 트랜잭션 밖에서는 실행되지 않는다.
- 주문 반영이 실패하면 결제도 '요청함'으로 되돌아간다. 결제 서버에는 결과가 남아 있으므로 [다음 조회](0003-payment-outside-transaction.md) 때 다시 확정한다.
- 늦은 승인에 재고가 부족한 것은 오류가 아니라 정상 흐름이다. 예외를 던지면 트랜잭션을 커밋할 수 없으므로, `sellIfAvailable`은 결과를 `false`로 알리고 같은 트랜잭션에서 주문 취소와 환불을 저장한다.

## 감수한 단점

- 결제를 잠근 트랜잭션이 장바구니, 주문, 재고까지 잠근다. 그만큼 잠금을 오래 쥔다.
- 이벤트를 쓰지만 느슨하게 분리된 것은 아니다. 받는 쪽의 오류가 결제 반영까지 되돌린다.
- 잠금 순서와 조회 순서를 지켜야 한다. 장바구니를 잠그기 전에 일반 조회를 하면 그 사이 바뀐 장바구니를 옛 값으로 읽는다. 이 규칙은 코드의 주석과 테스트로 남겼다.
- 이벤트를 보내는 코드만 보고는 이어지는 처리를 알 수 없다.

## 관련 코드와 테스트

- [`PaymentService`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/payment/application/PaymentService.java), [`PaymentResultListener`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/order/application/PaymentResultListener.java), [`PaymentApproved`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/payment/PaymentApproved.java)
- [`PaymentResultTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/payment/PaymentResultTest.java): `주문_반영이_실패하면_결제도_되돌리고_다시_확정한다`, `만료와_승인이_겹쳐도_재고가_맞는다`, `만료와_거절이_겹쳐도_재고가_맞는다`
- [`LateApprovalTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/payment/LateApprovalTest.java): `남은_재고_1개에_늦은_승인과_새_주문이_겹친다`
- [`OrderEmailTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/notification/OrderEmailTest.java): `결제를_반영하는_동안_더_담은_수량은_남는다`
