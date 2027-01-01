# 0006. MySQL 세션

- 결정일: 2026-12-30

## 상황

장바구니와 주문은 로그인해야 쓸 수 있고, 권한은 고객과 관리자로 나뉜다. 로그인 상태를 어디에 둘지 정해야 한다.

1~3단계에는 Redis와 캐시를 넣지 않는다. 필요하다는 것을 4단계의 부하 테스트로 확인한 뒤에 넣는다.

## 선택지

| 방법 | 장점 | 단점 |
|---|---|---|
| 서버 메모리 세션 | 추가로 저장할 곳이 없다 | 서버를 다시 켜면 모두 로그아웃되고, 여러 서버가 세션을 나눠 쓸 수 없다 |
| **MySQL 세션** | 이미 쓰는 DB만으로 다시 켜도 세션이 남고, 여러 서버가 함께 쓸 수 있다 | 세션을 읽고 쓰느라 DB를 사용한다 |
| Redis 세션 | 세션 조회가 업무 DB와 분리된다 | 운영할 시스템이 하나 늘어난다 |
| 토큰(JWT) | 서버가 상태를 저장하지 않는다 | 로그아웃한 토큰을 바로 막으려면 결국 서버에 상태를 저장해야 한다 |

## 결정과 이유

MySQL 세션을 선택했다. 로그아웃하면 그 세션을 바로 쓸 수 없고, 새 시스템을 더하지 않아도 서버를 다시 켰을 때 로그인이 유지된다.

- Spring Session JDBC를 쓰고, 세션 테이블도 다른 테이블처럼 Flyway로 만든다.
- 세션은 마지막 요청 후 2시간 동안 유지한다. 쿠키는 `HttpOnly`, `SameSite=Lax`다.
- 세션에는 회원 ID와 권한만 담은 `LoginMember`를 저장한다. 비밀번호 해시는 담지 않는다. Spring Session의 `PRINCIPAL_NAME`이 100자라 긴 이메일을 담지 못하므로 회원 ID를 이름으로 쓴다.
- 로그인하면 세션 ID를 바꿔, 로그인 전에 알려진 ID로 세션을 가로채지 못하게 한다.
- 로그인하지 않은 요청은 세션을 만들지 않는다.
- 쿠키로 인증하므로 CSRF 토큰을 확인한다.

## 감수한 단점

- 로그인한 요청마다 세션을 DB에서 읽는다. 주문과 같은 DB를 쓰므로 트래픽이 늘면 서로 영향을 준다. 얼마나 부담이 되는지는 아직 측정하지 않았다.
- 권한을 세션에 저장하므로, DB에서 권한을 바꿔도 이미 로그인한 세션에는 바로 반영되지 않는다.

## 관련 코드와 테스트

- [`SecurityConfig`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/member/security/SecurityConfig.java), [`AuthController`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/member/web/AuthController.java), [`LoginMember`](../../apps/internal/service/apps/api/src/main/java/com/notrevefc/store/member/LoginMember.java), [`V2__spring_session.sql`](../../apps/internal/service/apps/api/src/main/resources/db/migration/V2__spring_session.sql)
- [`LoginTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/member/LoginTest.java): `로그인하면_세션_ID가_바뀐다`, `로그아웃하면_기존_쿠키를_쓸_수_없다`, `세션은_회원_ID로_저장하고_비밀번호_해시를_담지_않는다`
- [`AuthorizationTest`](../../apps/internal/service/apps/api/src/test/java/com/notrevefc/store/member/AuthorizationTest.java): `로그인하지_않으면_401이다`, `고객은_관리자_API에_접근할_수_없다`
