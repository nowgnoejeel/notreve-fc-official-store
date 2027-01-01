# 1-1 프로젝트 기반과 회원 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 승인됨, 구현 완료 (2026-12-30). 실행 방식은 직접 구현(`superpowers:executing-plans`)

**Goal:** MySQL과 연결된 Spring Boot 모놀리스를 만들고, 가입·로그인·배송지 API를 CI에서 검증한다.

**Architecture:** `apps/internal/service`는 Gradle 멀티 프로젝트다. `apps/api`가 실행 앱이고, 업무 모듈은 `com.notrevefc.store` 아래의 패키지다. Spring Modulith가 모듈 경계를 검사한다. 로그인은 MySQL에 저장하는 서버 세션을 쓴다.

**Tech Stack:** Java 25, Spring Boot 4.2.1, Spring Modulith 2.2.0, MySQL 9.7, Flyway, Spring Session JDBC, Testcontainers, springdoc 3.3.1, Gradle 9.9.4 (Groovy)

**Spec:** `docs/superpowers/specs/2026-12-30-store-roadmap-and-phase1-design.md`

## 이 계획에서 승인받은 결정

| 항목 | 내용 |
|---|---|
| 기본 패키지 | `com.notrevefc.store` |
| API 경로 | `/api/...`, 관리자는 `/api/admin/...` |
| 오류 형식 | 표준 `ProblemDetail`에 `code` 추가. 입력 오류는 `errors: [{field, message}]`도 추가 |
| 비밀번호 | 8~64자, 공백 없는 ASCII 문자. BCrypt로 저장 (72바이트 제한 때문에 ASCII로 한정) |
| 이메일 | 앞뒤 공백을 지우고 소문자로 저장. 254자 이내 |
| 세션 | 마지막 요청 후 2시간 유지. 쿠키는 `HttpOnly`, `SameSite=Lax` |
| CSRF | Spring Security의 `csrf.spa()`. `XSRF-TOKEN` 쿠키 값을 `X-XSRF-TOKEN` 헤더로 보낸다 |
| 배송지 | 전 세계에서 쓰는 국제 주소 형식(`address1`, `address2` 등), 회원당 최대 10개, 기본 배송지 1개 |
| 관리자 계정 | `local` 프로필에서만 예시 계정을 자동 생성 |
| 예시 계정 비밀번호 | 두 계정 모두 `password1!` |
| API 문서 | 문서 경로는 항상 허용하고, `local`이 아니면 springdoc을 꺼서 404로 응답한다. 로그아웃은 필터가 처리해 자동으로 나오지 않으므로 소개 글에 적는다 |

## Global Constraints

- 다른 모듈의 하위 패키지(엔티티, 리포지토리)를 참조하지 않는다. 모듈 최상위 패키지의 타입만 공개한다.
- 1~3단계에는 Redis와 캐시를 넣지 않는다.
- 스키마는 Flyway로만 바꾼다. `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`.
- 시각은 `Instant`로 다루고 UTC `datetime(6)`로 저장한다.
- 통합 테스트는 H2가 아닌 Testcontainers의 `mysql:9.7`을 쓴다.
- 사용자에게 보이는 메시지는 한국어로 쓴다.
- 커밋과 병합 전에 메시지를 보여주고 승인받는다. worktree는 쓰지 않는다. 기능 브랜치는 `develop`에서 시작하고 `--no-ff`로 병합한 뒤 삭제한다.
- 각 작업의 커밋 전에 `CLAUDE.md`의 커밋 규칙대로 관련 문서를 최신화해 같은 커밋에 담는다.

## Review Focus

1. 같은 이메일로 동시에 가입: 1건만 성공하고 나머지는 500이 아닌 409 (Task 3)
2. 대소문자나 공백만 다른 이메일: 같은 계정으로 취급 (Task 3, 4)
3. 로그인 전 세션 ID를 로그인 후에도 사용: 세션 ID가 바뀌어야 함 (Task 4)
4. 다른 회원의 배송지 ID로 요청: 존재 여부를 알리지 않고 404 (Task 5)
5. 기본 배송지 삭제: 남은 배송지 중 하나가 기본이 됨 (Task 5)

## 파일 구조

```
apps/internal/service/
├─ settings.gradle, gradlew, gradle/wrapper/
├─ build-logic/                     included build
│  └─ src/main/groovy/notrevefc.java-conventions.gradle
├─ platform/build.gradle            java-platform
└─ apps/api/
   ├─ build.gradle
   └─ src/main/
      ├─ java/com/notrevefc/store/
      │  ├─ StoreApplication.java
      │  ├─ common/                 ErrorCode, BusinessException, ApiExceptionHandler
      │  └─ member/                 LoginMember, Role (공개)
      │     ├─ web/ application/ domain/ security/ seed/   (내부)
      └─ resources/ application.yaml, application-local.yaml, db/migration/
infra/docker/compose.yaml
.github/workflows/ci.yml
```

---

### Task 1: 실행되는 프로젝트 기반

**브랜치:** `feature/project-setup`

**Files:**
- Create: 위 구조의 Gradle 파일, `StoreApplication.java`, `application.yaml`, `application-local.yaml`, `infra/docker/compose.yaml`
- Test: `apps/api/src/test/java/com/notrevefc/store/IntegrationTest.java`, `StoreApplicationTest.java`

**Interfaces:**
- Produces: `@IntegrationTest` 애너테이션(`@SpringBootTest` + `@AutoConfigureMockMvc` + MySQL 컨테이너 `@ServiceConnection`), 플러그인 ID `notrevefc.java-conventions`, 프로젝트 `:platform`, `:apps:api`

- [x] **Step 1: Gradle 래퍼를 만든다.** Gradle이 설치돼 있지 않으므로 9.9.4 배포본을 임시 폴더에 받고, 공식 SHA-256과 비교한 뒤 `gradle wrapper --gradle-version 9.9.4`를 실행한다. `distributionSha256Sum`도 설정한다.
- [x] **Step 2: 빌드 파일을 작성한다.**
  - `platform`: `java-platform`. `spring-boot-dependencies:4.2.1`과 `spring-modulith-bom:2.2.0`을 가져오고 `springdoc-openapi-starter-webmvc-ui:3.3.1`을 제약으로 둔다.
  - `notrevefc.java-conventions`: Java 25 toolchain, UTF-8, JUnit Platform, `:platform` 적용
  - Spring Boot 플러그인은 `apps/api`에서 버전을 명시해 적용한다. `build-logic`의 의존성으로 넣으면 플러그인 ID로 찾지 못한다.
  - `apps/api`: starter `webmvc`, `data-jpa`, `validation`, `flyway`, `actuator`, `flyway-mysql`, `mysql-connector-j`, 테스트용 `testcontainers-mysql`, `spring-boot-testcontainers`
- [x] **Step 3: 실패하는 테스트를 작성한다.**

```java
@IntegrationTest
class StoreApplicationTest {
    @Test void 상태_확인_API가_UP을_반환한다() throws Exception {
        mvc.perform(get("/actuator/health"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.status").value("UP"));
    }
}
```

- [x] **Step 4:** `./gradlew :apps:api:test` → `StoreApplication`이 없어 FAIL
- [x] **Step 5: 앱과 설정을 작성한다.** Global Constraints의 JPA 설정과 `hibernate.jdbc.time_zone: UTC`를 넣고, actuator는 `health`만 노출한다.
- [x] **Step 6:** `./gradlew build` → `BUILD SUCCESSFUL`
- [x] **Step 7: 로컬 DB를 작성한다.** `compose.yaml`에 `mysql:9.7`, 프로젝트 이름 `notreve-fc-official-store`, DB `store`, `127.0.0.1:3306`, 이름 있는 볼륨, healthcheck. 접속 정보는 로컬 전용 값이며 `application-local.yaml`과 맞춘다.
- [x] **Step 8:** `docker compose -f infra/docker/compose.yaml up -d --wait` 후 `./gradlew :apps:api:bootRun --args='--spring.profiles.active=local'` → `curl localhost:8080/actuator/health`가 `UP`
- [x] **Step 9: 커밋** `build: Spring Boot 멀티 프로젝트 구성`

### Task 2: 모듈 경계 검사와 CI

**브랜치:** Task 1과 같은 `feature/project-setup`. 이 작업 뒤 `develop`에 병합한다.

**Files:**
- Create: `.github/workflows/ci.yml`, `common/package-info.java`
- Test: `ModularityTest.java`

- [x] **Step 1: 경계 검사 테스트를 작성한다.**

```java
class ModularityTest {
    @Test void 모듈_경계를_지킨다() {
        ApplicationModules.of(StoreApplication.class).verify();
    }
}
```

- [x] **Step 2: 검사가 실제로 동작하는지 확인한다.** 임시 모듈 `a`, `b`를 만들어 `b`가 `a.internal`의 타입을 참조하게 한다. `./gradlew test --tests '*ModularityTest'` → FAIL. 임시 모듈을 지우면 PASS.
- [x] **Step 3: CI를 작성한다.** `main`과 `develop`의 push와 pull request에서 실행한다. `actions/checkout@v7`, `actions/setup-java@v6`(temurin 25), `gradle/actions/setup-gradle@v6`, 작업 폴더 `apps/internal/service`, 명령 `./gradlew build`, 권한 `contents: read`.
- [x] **Step 4: 커밋** `test: 모듈 경계 검사 추가`, `ci: 빌드와 테스트 자동화`
- [x] **Step 5:** 병합하고 푸시한 뒤 `gh run watch` → 성공

### Task 3: 회원 가입

**브랜치:** `feature/member-signup`

**Files:**
- Create: `db/migration/V1__member.sql`, `common/*`, `member/Role.java`, `member/domain/{Member,MemberRepository}.java`, `member/application/{MemberService,MemberErrorCode}.java`, `member/web/MemberController.java`, `member/security/SecurityConfig.java`
- Test: `member/MemberSignupTest.java`

**Interfaces:**
- Produces:
  - `enum Role { CUSTOMER, ADMIN }`
  - `interface ErrorCode { HttpStatus status(); String code(); String message(); }`
  - `class BusinessException extends RuntimeException { BusinessException(ErrorCode code) }`
  - `long MemberService.signUp(String email, String rawPassword, String name)`
  - `static String Member.normalizeEmail(String email)`
- API: `POST /api/members` `{email, password, name}` → 201 `{id, email, name}`

**테이블 `member`:** `id bigint` 자동 증가, `email varchar(254) collate utf8mb4_0900_as_cs` 고유, `password_hash varchar(100)`, `name varchar(50)`, `role varchar(20)`, `created_at datetime(6)`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `가입하면_고객_권한으로_저장된다` | 201, DB의 `role`은 `CUSTOMER`, `password_hash`는 `{bcrypt}`로 시작 |
| `이메일은_공백을_지우고_소문자로_저장한다` | `" Fan@Example.com "` → `fan@example.com` |
| `대소문자만_다른_이메일은_중복이다` | 409, `code=EMAIL_DUPLICATED` |
| `같은_이메일로_동시에_가입하면_한_건만_성공한다` | 동시 요청 10건 → 201 1건, 409 9건 |
| `잘못된_입력은_항목별로_알려준다` | 비밀번호 7자, 65자, 한글 포함, 빈 이름 → 400, `code=INVALID_INPUT`, `errors[].field` |
| `길이_제한을_넘는_이메일과_이름은_거절한다` | 254자 넘는 이메일, 51자 이름 → 400 |
| `비밀번호는_8자부터_64자까지_쓸_수_있다` | 8자, 64자 → 201 |
| `읽을_수_없는_본문은_잘못된_입력이다` | 깨진 JSON → 400, `code=INVALID_INPUT` |
| `응답에_비밀번호가_없다` | 응답 본문에 `password`가 없음 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*MemberSignupTest'` → FAIL
- [x] **Step 3: 구현한다.** starter `security`를 추가한다. `SecurityConfig`는 `csrf.spa()`를 쓰고 `POST /api/members`, `/actuator/health`를 허용하며 나머지는 인증을 요구한다. 서버 오류가 403으로 바뀌지 않도록 `ERROR` 디스패치도 허용한다. 중복은 고유 제약 위반을 `EMAIL_DUPLICATED`로 바꿔 처리한다. 비밀번호는 `PasswordEncoderFactories.createDelegatingPasswordEncoder()`로 저장한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(member): 회원 가입 추가` 후 병합

### Task 4: 로그인과 권한

**브랜치:** `feature/member-login`

**Files:**
- Create: `db/migration/V2__spring_session.sql`, `member/LoginMember.java`, `member/web/{AuthController,MemberResponse}.java`, `member/security/MemberUserDetailsService.java`
- Modify: `SecurityConfig.java`, `MemberController.java`, `MemberService.java`, `MemberErrorCode.java`, `Member.java`, `MemberRepository.java`, `application.yaml`
- Test: `member/LoginTest.java`, `member/AuthorizationTest.java`, `CsrfCookie.java`, `IntegrationTest.java`, `MemberSignupTest.java`

**Interfaces:**
- Consumes: `Role`, `Member.normalizeEmail`
- Produces: `record LoginMember(long id, Role role) implements AuthenticatedPrincipal, Serializable`. `getName()`은 회원 ID다. 다른 모듈의 컨트롤러는 `@AuthenticationPrincipal LoginMember`로 받는다.
  - 테스트용 `CsrfCookie.csrfCookie()`: CSRF 토큰을 실제 쿠키와 헤더로 보낸다. `with(csrf())`는 함께 쓰는 필터 설정을 바꾸므로 쓰지 않는다.
- API: `POST /api/auth/login` `{email, password}` → 200 `{id, email, name, role}`, `POST /api/auth/logout` → 204, `GET /api/members/me` → 200

**주의:** Spring Session의 `PRINCIPAL_NAME`은 `VARCHAR(100)`이라 긴 이메일을 담지 못한다. 인증 객체의 `getName()`은 회원 ID를 돌려줘야 한다. 비밀번호 해시는 세션에 저장하지 않는다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `로그인하면_내_정보를_볼_수_있다` | `SESSION` 쿠키로 `/api/members/me` 200, 쿠키는 `HttpOnly`, `SameSite=Lax` |
| `가입할_때와_대소문자가_달라도_로그인된다` | 200 |
| `없는_이메일과_틀린_비밀번호의_응답이_같다` | 둘 다 401, `code=LOGIN_FAILED`, 같은 본문 |
| `비밀번호_길이_제한을_넘겨도_로그인_실패로_응답한다` | 100자 비밀번호 → 401, `code=LOGIN_FAILED` |
| `빠진_입력은_항목별로_알려준다` | 이메일이나 비밀번호 없음 → 400, `code=INVALID_INPUT` |
| `로그인하면_세션_ID가_바뀐다` | 로그인 전후 `SESSION` 쿠키 값이 다름 |
| `이메일이_100자를_넘어도_로그인된다` | 200 |
| `세션은_회원_ID로_저장하고_비밀번호_해시를_담지_않는다` | `PRINCIPAL_NAME`은 회원 ID, 유지 시간은 2시간 |
| `로그아웃하면_기존_쿠키를_쓸_수_없다` | 204 후 `/me` 401 |
| `CSRF_토큰이_없으면_거절한다` | 토큰 없음 403, 쿠키 값을 헤더로 보내면 200 (`with(csrf())`를 쓰지 않고 확인) |
| `로그인하지_않으면_401이다` | `code=LOGIN_REQUIRED`, 세션을 만들지 않음 |
| `고객은_관리자_API에_접근할_수_없다` | 테스트용 `/api/admin/ping`: 고객 403 `ACCESS_DENIED`, 관리자 200 |

- [x] **Step 2:** `--tests '*LoginTest' --tests '*AuthorizationTest'` → FAIL
- [x] **Step 3: 구현한다.** starter `session-jdbc`를 추가한다. V2는 Spring Session 4.2.0의 `schema-mysql.sql`을 그대로 쓰고, 자동 스키마 생성은 끈다. 로그인은 `AuthenticationManager`로 인증하고 세션 ID를 바꾼 뒤 `SecurityContextRepository`에 저장한다. `/api/admin/**`는 `ADMIN`만 허용한다. 401과 403도 `ProblemDetail`로 응답한다. 로그인하지 않은 요청이 세션을 만들지 않도록 요청 캐시를 끈다. 세션 유지 시간과 쿠키는 위 결정 표를 따른다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(member): 세션 로그인과 권한 추가` 후 병합

### Task 5: 배송지

**브랜치:** `feature/member-address`

**Files:**
- Create: `db/migration/V3__member_address.sql`, `member/domain/{Address,AddressDetails,AddressRepository}.java`, `member/application/AddressService.java`, `member/web/{AddressController,CountryCode}.java`
- Modify: `Member.java`, `MemberRepository.java`, `MemberErrorCode.java`
- Test: `member/AddressTest.java`

**Interfaces:**
- Consumes: `LoginMember`, `BusinessException`
- Produces: 주문 모듈에 공개할 조회 API는 1-3에서 정한다.
- API (모두 `/api/members/me/addresses`): `GET`, `POST` 201, `PUT /{id}`, `DELETE /{id}` 204, `PUT /{id}/default` 204
- 응답에는 아래 항목에 `id`, `isDefault`를 더한다.

| 항목 | 길이 | 필수 | 설명 |
|---|---|---|---|
| `recipient` | 100 | O | 받는 사람 |
| `phone` | 30 | O | 국가번호를 포함할 수 있음 |
| `countryCode` | 2 | O | ISO 3166-1 alpha-2 대문자 (`GB`, `KR`, `US`) |
| `address1` | 255 | O | 도로명, 번지 |
| `address2` | 255 | | 동, 호수, 건물명 |
| `city` | 100 | O | 도시 |
| `state` | 100 | | 주, 도, 지역. 없는 나라가 있음 |
| `postalCode` | 20 | | 우편번호. 없는 나라가 있음 |

국가별 우편번호 형식은 검사하지 않는다. 앞뒤 공백을 지우고, 비어 있는 선택 항목은 `null`로 저장한다.

**기본 배송지**는 `member.default_address_id` 한 칸에 저장해 항상 최대 1개가 되게 한다. 배송지를 바꾸는 요청은 회원 행을 잠가 10개 제한과 기본값이 동시 요청에도 맞게 한다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `여러_나라의_주소를_저장한다` | `GB`, `KR`, `US` 주소가 입력한 그대로 조회됨 |
| `주와_우편번호가_없는_주소도_저장한다` | `HK` 주소에 `state`, `postalCode` 없이 201, 조회하면 `null` |
| `없는_국가_코드는_거절한다` | `ZZ`, `gb`, `GBR` → 400, `INVALID_INPUT`, `errors[].field=countryCode` |
| `첫_배송지는_기본_배송지가_된다` | `isDefault=true` |
| `기본_배송지를_바꾸면_하나만_기본이다` | 목록에서 `isDefault=true`가 정확히 1개 |
| `기본_배송지를_지우면_최근에_추가한_배송지가_기본이_된다` | 가장 큰 `id`가 기본 |
| `열한_번째_배송지는_거절한다` | 409, `code=ADDRESS_LIMIT_EXCEEDED` |
| `아홉_개일_때_동시에_추가해도_10개를_넘지_않는다` | 동시 요청 5건 → 총 10개 |
| `다른_회원의_배송지는_404다` | `PUT`, `DELETE`, `PUT /default` 모두 `ADDRESS_NOT_FOUND`이고 데이터는 그대로 |
| `앞뒤_공백을_지우고_비어_있는_선택_항목은_null로_저장한다` | DB에 저장된 값 |
| `필수_항목이_없으면_거절한다`, `길이_제한까지만_저장한다` | 400, 항목별 `errors` |
| `배송지를_수정해도_기본_배송지는_그대로다` | `PUT` 200, `isDefault` 유지 |
| `기본이_아닌_배송지를_지우면_기본_배송지는_그대로다` | 기본값 유지 |
| `마지막_배송지를_지운_뒤_추가하면_다시_기본이_된다` | 빈 목록 → `isDefault=true` |

- [x] **Step 2:** `--tests '*AddressTest'` → FAIL
- [x] **Step 3: 구현한다.** 국가 코드는 `Locale.getISOCountries()`로 검사한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(member): 배송지 관리 추가` 후 병합

### Task 6: 예시 계정과 API 문서

**브랜치:** `feature/local-dev`

**Files:**
- Create: `member/seed/LocalMemberSeeder.java`, `common/OpenApiConfig.java`
- Modify: `SecurityConfig.java`, `application.yaml`, `application-local.yaml`, `docs/backlog.md`
- Test: `member/LocalMemberSeederTest.java`, `ApiDocsTest.java`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `로컬에서는_예시_계정을_한_번만_만든다` | 두 번 실행해도 `admin@notrevefc.local`(ADMIN), `fan@notrevefc.local`(CUSTOMER) 각 1건 |
| `기본_프로필에는_예시_계정_생성기가_없다` | `LocalMemberSeeder` 빈이 없음 |
| `API_문서에_회원_API가_있다` | springdoc을 켠 상태에서 `/v3/api-docs` 200, `/api/members` 포함 |
| `기본_프로필에서는_API_문서를_열지_않는다` | `/v3/api-docs`가 200이 아님 |

- [x] **Step 2:** `--tests '*LocalMemberSeederTest' --tests '*ApiDocsTest'` → FAIL
- [x] **Step 3: 구현한다.** 생성기는 `@Profile("local")` `ApplicationRunner`다. API 문서도 `local`에서만 켠다. `docs/backlog.md`에 공개 서버의 관리자 계정 생성 방법과 로그인 시도 횟수 제한을 적고, 다시 볼 시점은 공개 배포 전으로 한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5:** 로컬에서 실행해 Swagger UI가 열리고 예시 계정으로 로그인되는지 확인
- [x] **Step 6: 커밋** `feat(member): 로컬 예시 계정 추가`, `feat(common): API 문서 화면 추가` 후 병합하고 푸시. CI 성공 확인.
