# 0002. 재고 동시성 제어

- 결정일: 2026-12-30

## 상황

주문을 만들면 재고를 10분간 선점한다. 판매 가능 수량은 `실재고 − 선점 수량`이고 어떤 경우에도 음수가 되면 안 된다.

- 마지막 한 벌에 여러 고객의 주문이 동시에 몰릴 수 있다.
- 한 주문에 여러 상품이 있으면 하나라도 부족할 때 전체를 거절하고, 부족한 품목을 모두 알려준다.
- 주문 만료, 고객 취소, 새 주문이 같은 선점을 동시에 풀려고 할 수 있다.

## 선택지

| 방법 | 장점 | 단점 |
|---|---|---|
| **비관적 잠금** (`SELECT ... FOR UPDATE`) | 잠근 뒤 엔티티에서 규칙을 확인한다. 부족한 품목을 한 번에 알 수 있다 | 같은 재고를 바꾸는 요청이 차례를 기다린다 |
| 낙관적 잠금 (버전 확인) | 기다리지 않고 읽는다 | 충돌하면 처음부터 다시 시도해야 한다 |
| 조건부 `UPDATE` | 쿼리 하나로 확인과 변경을 끝낸다 | 수량 규칙이 SQL에 들어가고, 부족한 품목을 알려면 따로 조회해야 한다 |

## 결정과 이유

비관적 잠금을 선택했다. 수량 규칙을 엔티티에 두고, 부족한 품목을 한 번에 알려주기 쉽기 때문이다.

- 규칙은 `Stock`에 있다. DB에도 `reserved >= 0 and on_hand >= reserved` 제약을 두어 코드가 틀려도 잘못된 수량이 저장되지 않게 한다.
- 한 주문의 재고는 모두 모아 옵션 ID 순서로 한 번에 잠근다. 상품을 담은 순서가 반대인 두 주문이 서로를 기다리지 않는다.
- 모듈 전체의 잠금 순서는 결제 → 장바구니 → 주문 → 재고다. 결제된 주문의 취소만 주문 → 결제 → 재고 순이다. 이때 결제는 이미 승인으로 정해졌고, 그런 결제를 잠근 쪽은 주문을 잠그지 않으므로 교착되지 않는다.
- 선점을 풀 때는 주문을 잠근 뒤 상태를 다시 확인한다. 만료와 취소가 겹쳐도 한 번만 풀린다.
- 수량이 바뀔 때마다 이유, 수량, 관련 주문이나 관리자를 같은 트랜잭션에서 이력으로 남긴다.

## 감수한 단점

- 같은 사이즈를 사려는 주문은 재고 행에서 차례를 기다린다. 발매처럼 한 상품에 주문이 몰릴 때의 한계는 아직 측정하지 않았다. 4단계에서 부하 테스트로 확인한다.
- 새 기능도 정해진 잠금 순서를 지켜야 한다. 순서를 어긴 코드는 컴파일이나 모듈 검사로 찾을 수 없다.

## 관련 코드와 테스트

- [`StockService`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/inventory/application/StockService.java), [`Stock`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/inventory/domain/Stock.java), [`StockRepository`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/inventory/domain/StockRepository.java), [`V4__inventory.sql`](../../apps/internal/service/apps/api/src/main/resources/db/migration/V4__inventory.sql)
- [`OrderService`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/order/application/OrderService.java), [`OrderReleaseService`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/order/application/OrderReleaseService.java)
- [`OrderCreateTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/order/OrderCreateTest.java): `재고_1개에_동시_100명이_주문하면_1건만_성공한다`, `부족한_항목을_모두_알려준다`, `여러_회원이_동시에_다시_주문해도_교착되지_않는다`
- [`StockReservationTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/inventory/StockReservationTest.java): `순서가_반대인_선점도_교착되지_않는다`
- [`OrderReleaseTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/order/OrderReleaseTest.java): `취소와_만료와_새_주문이_겹쳐도_한_번만_푼다`
