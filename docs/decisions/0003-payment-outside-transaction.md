# 0003. 트랜잭션 밖의 결제 호출과 결과 불명 처리

- 결정일: 2026-12-30

## 상황

결제 서버는 스토어가 통제하지 못하는 외부 시스템이다. 응답이 늦을 수 있고, 승인한 뒤 응답만 유실될 수도 있다. 이때 실패로 처리하면 고객의 돈은 빠져나갔는데 주문은 없는 상태가 된다.

결제 서버는 DB 트랜잭션에 참여하지 않는다. 스토어의 트랜잭션을 되돌려도 이미 승인된 결제는 취소되지 않는다.

## 선택지

| 방법 | 장점 | 단점 |
|---|---|---|
| 주문 트랜잭션 안에서 호출 | 코드가 한 흐름으로 이어진다 | 응답을 기다리는 동안 DB 연결과 잠금을 쥔다. 서버가 꺼지면 결제를 요청한 기록까지 사라진다 |
| **기록을 커밋하고, 트랜잭션 밖에서 호출한 뒤, 결과를 따로 반영** | 기다리는 동안 DB 자원을 쥐지 않는다. 요청한 기록이 항상 남는다 | 중간 상태와, 결과를 나중에 확정하는 작업이 필요하다 |

## 결정과 이유

두 번째 방법을 선택했다. 결제는 세 부분으로 나뉜다.

1. **트랜잭션:** 주문을 잠가 '결제 확인 중'으로 바꾸고 결제 기록을 저장한다.
2. **트랜잭션 밖:** 결제 서버를 호출한다. 연결은 1초, 응답은 5초까지 기다린다.
3. **트랜잭션:** 결제를 잠그고 결과를 결제, 장바구니, 주문, 재고에 함께 반영한다.

호출하는 메서드에는 `Propagation.NEVER`를 지정해, 트랜잭션 안에서 부르면 바로 예외가 난다.

**결과를 모르는 것은 실패가 아니다.** 시간 초과, 연결 실패, 예상하지 못한 응답은 모두 '모름'으로 다루고 확정될 때까지 재고 선점을 유지한다.

| 시점 | 처리 |
|---|---|
| 요청 10초 뒤부터 1분까지 | 10초마다 결과를 조회한다. '기록 없음'은 요청이 아직 도착하지 않은 것일 수 있어 무시한다 |
| 1분부터 30분까지 | 1분마다 조회한다. '기록 없음'이면 결제 실패로 끝낸다 |
| 30분 | 주문을 만료시켜 선점을 풀고, 결제를 관리자 확인 목록에 올린다 |
| 24시간까지 | 10분마다 더 조회한다. 알림까지 유실됐을 때 고객의 돈이 빠져나간 것을 놓치지 않기 위해서다 |

- 고객의 결제 요청, 결제 서버의 알림, 주기적인 조회가 같은 결과를 동시에 가져올 수 있다. 모두 `PaymentService.apply`로만 반영하고, 결제를 잠근 뒤 상태를 확인하므로 한 번만 처리된다.
- 만료된 뒤 승인이 확인되면 재고를 다시 확보해 주문을 확정한다. 재고가 없으면 자동으로 환불한다.
- 환불도 같은 방식이다. 환불할 내용을 먼저 저장하고 트랜잭션 밖에서 요청한다. 다시 시도할 때 같은 환불 번호를 써서 두 번 환불되지 않게 한다.

## 감수한 단점

- 결과를 모르는 주문은 최대 약 30분 동안 재고를 묶어 둔다.
- 고객은 결제 직후 성공이나 실패가 아닌 '결제 확인 중'을 볼 수 있다.
- 24시간이 지나도 결과를 모르면 더 조회하지 않는다. 늦은 알림은 처리하지만, 알림도 오지 않으면 관리자가 직접 확인해야 한다.
- 결제 상태, 조회 작업, 확인 목록이 늘어 코드가 복잡해졌다.

## 관련 코드와 테스트

- [`OrderPaymentService`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/order/application/OrderPaymentService.java), [`PaymentService`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/payment/application/PaymentService.java), [`PaymentCheckJob`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/payment/application/PaymentCheckJob.java), [`RefundService`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/payment/application/RefundService.java)
- [`OrderPaymentTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/order/OrderPaymentTest.java): `결제사를_호출하는_동안_트랜잭션이_없다`, `결과를_모르면_확인_중으로_남긴다`, `연달아_결제해도_한_번만_요청한다`
- [`PaymentResultTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/payment/PaymentResultTest.java): `응답이_유실돼도_조회해서_확정한다`, `알림이_응답보다_먼저_와도_한_번만_처리한다`, `요청하고_30분이_지나면_만료시킨다`
- [`LateApprovalTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/payment/LateApprovalTest.java): `만료된_뒤_승인됐는데_재고가_없으면_환불한다`
- [`RefundTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/payment/RefundTest.java): `환불_응답이_유실되면_같은_번호로_다시_요청한다`
