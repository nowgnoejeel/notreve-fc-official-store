# 0005. DB에 저장한 뒤 보내는 메일

- 결정일: 2026-12-30 (재시도 간격과 횟수는 2026-12-31)

## 상황

주문 확정, 발송, 취소를 메일로 알린다. 메일 서버가 꺼져 있어도 주문은 완료되어야 하고, 복구되면 메일이 가야 한다. 반대로 되돌아간 주문의 메일은 나가면 안 된다.

## 선택지

| 방법 | 장점 | 단점 |
|---|---|---|
| 주문을 처리하면서 바로 발송 | 가장 단순하다 | 메일 장애가 주문을 막는다. 보낸 뒤 주문이 되돌아가면 메일을 취소할 수 없다 |
| 주문을 커밋한 뒤 발송 | 메일 장애가 주문을 막지 않는다 | 커밋한 직후 서버가 꺼지거나 발송이 실패하면 보낼 메일을 잃는다 |
| **보낼 내용을 주문과 함께 DB에 저장하고 별도 작업이 발송** | 주문과 메일이 함께 저장되고, 실패해도 다시 보낼 수 있다 | 테이블과 발송 작업이 늘고, 메일이 조금 늦게 간다 |

## 결정과 이유

세 번째 방법(아웃박스)을 선택했다. 메일 장애가 주문을 막지 않고, 주문이 확정됐으면 보낼 메일도 반드시 남는다.

- `order`는 결제 완료, 발송, 취소를 이벤트로 알리고 `notification`을 모른다. `OrderEmailListener`가 같은 트랜잭션에서 받는 주소, 제목, 본문을 저장한다.
- 10초마다 작업이 저장된 메일을 보낸다. 보내는 동안에는 트랜잭션이 없다.
- 보내기 **전에** 시도 횟수와 다음 시각을 저장한다. 작업이 겹쳐도 같은 메일을 또 보내지 않고, 보내는 중에 서버가 꺼져도 나중에 다시 시도한다.
- 실패하면 1분, 5분, 30분, 2시간, 6시간, 12시간 뒤 다시 보낸다. 약 20시간의 장애까지 자동으로 회복한다. 일곱 번 모두 실패하면 `FAILED`로 두고 오류 로그를 남긴다.
- 메일 서버의 상태는 `/actuator/health`에서 뺐다. 메일 서버가 꺼졌다고 스토어 전체를 `DOWN`으로 알리지 않는다.

## 감수한 단점

- **같은 메일이 두 번 갈 수 있다.** 보낸 직후 결과를 저장하기 전에 서버가 꺼지면 다시 보낸다. SMTP로는 정확히 한 번을 보장할 수 없고, 못 받는 것보다 두 번 받는 편이 낫다고 판단했다.
- 메일이 정상일 때도 최대 10초 정도 늦게 나가기 시작한다.
- 메일을 **저장**하지 못하면 주문 처리도 되돌아간다. 막지 않는 것은 메일 서버의 장애이지 DB의 오류가 아니다.
- `FAILED`가 된 메일을 다시 보내는 관리자 기능은 없다.

## 관련 코드와 테스트

- [`EmailService`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/notification/application/EmailService.java), [`OrderEmailListener`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/notification/application/OrderEmailListener.java), [`Email`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/notification/domain/Email.java), [`V20__email.sql`](../../apps/internal/service/apps/api/src/main/resources/db/migration/V20__email.sql)
- [`OrderEmailTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/notification/OrderEmailTest.java): `메일_서버가_꺼져도_주문이_완료되고_복구_후_보낸다`, `메일을_저장하지_못하면_주문도_되돌린다`
- [`EmailTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/notification/EmailTest.java): `되돌린_트랜잭션의_메일은_보내지_않는다`, `발송_작업이_겹쳐도_한_번만_보낸다`, `실패하면_간격을_늘려_다시_시도한다`
