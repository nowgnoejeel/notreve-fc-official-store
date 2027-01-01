# 0001. 업무별 모듈 구조의 모놀리스

- 결정일: 2026-12-30

## 상황

회원, 카탈로그, 재고, 장바구니, 주문, 결제, 배송, 알림까지 넓은 업무를 빠르게 개발해야 한다. 이후 단계에서 반품, 프로모션, 예약 판매가 더해져도 업무가 서로 엉키지 않아야 한다.

서비스 분리(MSA)는 프로젝트의 범위에서 뺐다. 모놀리스로 전체 업무를 구현한 뒤, 트래픽을 재현해 한계를 측정하고 필요한 만큼만 개선한다.

## 선택지

| 방법 | 장점 | 단점 |
|---|---|---|
| 계층별 구조 | 시작이 가장 빠르고 익숙하다 | 기능이 늘면 주문이 재고, 쿠폰, 배송과 엉킨다 |
| **업무별 모듈 구조** | 업무 경계가 드러나고, DB 트랜잭션 하나로 묶을 수 있다 | 초반에 경계를 정해야 한다 |
| 전체 헥사고날 | 업무 규칙이 기술과 완전히 분리된다 | 모든 기능에 변환 코드가 붙어 개발이 느리다 |

## 결정과 이유

업무별 모듈 구조를 선택했다. 빠르게 개발하면서도 업무가 엉키지 않게 하려는 목적에 맞는다.

- 모듈은 `com.notrevefc.store` 바로 아래의 패키지다. 최상위 패키지의 타입만 공개하고, 엔티티와 리포지토리가 있는 하위 패키지는 다른 모듈이 참조하지 않는다.
- 모듈 간 순환 의존을 금지한다. `order`가 `payment`를 호출하므로, 반대 방향인 결제 결과는 [이벤트로 전달](0004-synchronous-payment-events.md)한다.
- 이 규칙은 사람이 지키는 약속으로 두지 않고 Spring Modulith 테스트로 검사한다. 어기면 CI가 실패한다.
- 인터페이스는 결제와 메일 같은 외부 연동에만 둔다.

## 감수한 단점

- 모듈 사이에는 외래 키를 만들지 않는다. 다른 모듈의 ID가 실제로 있는지는 DB가 막아주지 않으므로, 상품 옵션과 재고 행처럼 함께 있어야 하는 데이터는 같은 트랜잭션에서 만든다.
- 여러 모듈이 한 트랜잭션에 참여하므로 잠금 순서를 모듈 전체에서 맞춰야 한다. 순서는 [0002](0002-stock-concurrency.md)와 [0004](0004-synchronous-payment-events.md)에 적었다.
- 모듈마다 따로 배포하거나 서버를 늘릴 수 없다.

## 관련 코드와 테스트

- [`Inventory`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/inventory/Inventory.java), [`Payments`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/payment/Payments.java): 모듈이 공개하는 서비스의 예
- [`ModularityTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/ModularityTest.java): `모듈_경계를_지킨다`
