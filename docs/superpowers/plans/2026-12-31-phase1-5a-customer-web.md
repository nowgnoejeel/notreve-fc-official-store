# 1-5 ① 고객 화면 설계와 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 승인됨, 구현 완료 (2026-12-31). 실행 방식은 직접 구현(`superpowers:executing-plans`)
- 이후 변경 (2027-01-01): 수정한 로고, 배너, 배지는 저장소의 `public/brand/`에 커밋하고 배너 번호를 1~4로 당겼다. 이 문서의 "고친 이미지는 커밋하지 않는다", "화면 캡처는 대체 이미지로 찍는다"는 규칙은 더 쓰지 않는다. 지금 기준은 1단계 설계 1장과 8장에 있다

**Goal:** 고객이 화면에서 상품을 찾아 마킹을 고르고, 장바구니에 담아 주문·결제하고, 주문 내역에서 이어서 결제하거나 취소할 수 있다.

**Architecture:** Next.js가 `/api`와 `/images`를 백엔드로 중계해 브라우저는 주소 하나만 쓴다. 상품 화면은 Next.js 서버가, 로그인이 필요한 화면은 브라우저가 API를 호출한다. TypeScript 타입은 백엔드의 API 문서에서 만들고, 업무 규칙과 금액 계산은 백엔드에만 둔다.

**Tech Stack:** Node.js 26, npm workspaces, Next.js 16.5.3(App Router), React 19.3.1, TypeScript 5.9.3, Tailwind CSS 4.3.5, TanStack Query 5.109.0, lucide-react 1.98.0, openapi-typescript 7.13.0, openapi-fetch 0.17.0, ESLint 9, Vitest 5.1.2, Playwright 1.66.1

**Spec:** `docs/superpowers/specs/2026-12-30-store-roadmap-and-phase1-design.md` 5장, 6장, 7장, 8장

## 결정

### 사용자가 정한 것 (2026-12-31)

| 항목 | 내용 | 고르지 않은 안 |
|---|---|---|
| 1-5 나누기 | ① 고객 화면, ② 관리자 화면, ③ 전체 Compose·지표·README·기술 결정 기록 | 한 번에 진행 |
| 화면 구성 | 에버튼 스토어 캡처를 따른 시안 `.superpowers/mockups/customer-web-v2.html`로 확정. 지원하지 않는 기능은 뺀다 | 직접 만든 초록·크림 시안과 흰색·검정 시안 |
| 색 | 흰 바탕과 검은 버튼. 로그인과 가입 화면은 엠블럼의 파랑 `#012a83`, 오른쪽 양옆은 더 어두운 `#011f63` | 짙은 초록과 크림. 로그인 화면에 레퍼런스의 파랑 `#1a009c`, `#08009e`: 엠블럼과 색이 어긋남 |
| 결제 위치 | 주문 화면에서 주문 생성과 결제를 이어서 요청한다. 끝내지 못한 결제만 주문 상세에서 이어 한다 | 주문 상세에서만 결제 |
| 로고, 배너, 상품 사진 | 원본은 로컬에서만 쓰고 Git에서 제외한다. 저장소에는 직접 그린 대체 이미지를 둔다 | 공개 저장소에 올림: 상표권과 저작권 문제. 비공개 전환: 채용 담당자마다 권한이 필요 |
| 예시 상품 | 사진이 있는 12개(유니폼, 반바지, 양말 × 홈, 원정, 서드, 골키퍼)를 넣고, 기존 상품은 분류와 상태를 보여줄 만큼 남긴다 | 기존 상품만 사용 |
| 세부 위치와 애니메이션 | 시안이 아니라 구현한 화면에서 조정한다. 화면을 만드는 Task마다 커밋 전에 사용자가 직접 확인한다 | 시안에서 모두 조정: 버릴 코드에 맞추게 됨 |
| 통화 | 파운드를 유지한다 | 원화로 통일: 영국 구단과 지역별 배송비에 맞지 않고, 3단계의 다중 통화는 어차피 필요함 |
| 언어 | 화면은 모두 영어로 만들고, 다국어는 이후 단계에서 더한다 | 한국어 화면: 파운드와 어울리지 않음. 지금 다국어: 상품과 메일의 저장 구조까지 바꿔야 함 |
| 연결 방식 | Next.js가 `/api`, `/images`를 백엔드로 중계 | Next.js 서버가 모든 API를 대신 호출: 쿠키와 CSRF 전달 코드가 늘어남. 브라우저가 직접 호출: CORS와 쿠키 설정이 더 필요함 |

### 이 계획에서 승인받은 결정 (2026-12-31)

| 항목 | 결정 | 고르지 않은 안 | 이유 |
|---|---|---|---|
| A. 스타일 | Tailwind CSS | CSS Modules: 의존성이 없지만 화면마다 CSS 파일을 따로 써야 함 | 화면 수가 많아 적은 코드로 모양을 맞추기 쉽다 |
| B. 브라우저의 데이터 관리 | TanStack Query | 직접 작성: 의존성이 없지만 로딩, 오류, 다시 불러오기를 화면마다 구현해야 함 | 결제 확인 중 주기적 조회와 장바구니 갱신에 필요한 기능이 있다 |
| C. 테스트 | 계산과 변환은 Vitest, 구매 흐름은 실제 백엔드를 띄운 Playwright | 컴포넌트 테스트까지 작성: 더 촘촘하지만 화면을 고칠 때마다 함께 고쳐야 함 | 화면은 시연용이고, 업무 규칙은 백엔드 테스트가 이미 검증한다 |
| D. API 문서의 응답 형태 | 응답 필드는 필수로, 값이 없을 수 있는 필드는 `null` 가능으로 표시한다 | 프론트엔드에서 매번 값이 있는지 확인: 백엔드는 그대로지만 타입이 실제와 다름 | 지금 문서로 만들면 모든 응답 필드가 `price?: number`가 된다 |
| E. 백로그의 예시 데이터 생성 실패 | Task 3에서 함께 해결한다 | ③에서 처리 | 예시 상품을 바꿀 때 같은 코드를 고친다 |

구현 방식으로 정한 것:

| 항목 | 내용 | 이유 |
|---|---|---|
| TypeScript | 최신 7.1 대신 5.9.3 | `openapi-typescript`가 5.x만, `eslint-config-next`가 6.1 미만만 지원한다 |
| ESLint | 최신 10 대신 9 | 10은 `eslint-config-next`의 플러그인과 버전이 맞지 않는다는 경고가 난다 |
| 백엔드의 영어 문구 | 화면과 메일에 나오는 오류, 입력 검증, 상태 변경 사유, 메일, 예시 데이터를 영어로 바꾼다. 로그, 개발자용 예외, API 설명, 주석은 한국어로 둔다 | 화면은 백엔드의 오류 문구와 상품명을 그대로 보여주므로 화면만 바꾸면 두 언어가 섞인다 |
| 다국어 준비 | 화면 문구는 `lib/labels.ts`와 각 `features/<업무>/messages.ts`에 모은다. 번역 라이브러리와 언어별 주소는 넣지 않는다 | 나중에 언어 파일로 옮기기 쉽게만 하고, 아직 쓰지 않는 구조는 만들지 않는다 |
| 로컬 전용 이미지 | 상품 사진은 `docs/product-image/`, 로고와 배너는 `apps/web/public/local/`에 두고 둘 다 Git에서 제외한다. 파일이 없으면 대체 이미지를 쓴다 | 이미지가 없는 CI와 새로 받은 저장소에서도 똑같이 실행된다 |
| 마킹 미리보기 | 유니폼 종류(`kitType`)별 뒷면 이미지 위에 이름과 번호를 그린다 | 상품 API에는 어느 사진이 뒷면인지 알려주는 값이 없다 |
| 글꼴 | Inter를 패키지로 넣어 직접 제공. 회원이 입력한 한글 이름과 주소는 시스템 글꼴로 보여준다 | 외부 글꼴 서버에 의존하지 않는다 |
| 이미지 | `next/image` 대신 `<img>` | 예시 이미지가 작고, 이미지 변환 부하를 Next.js에 더하지 않는다 |
| 캐시 | 상품 조회에 `cache: 'no-store'` | 1~3단계에는 캐시를 넣지 않기로 했다 |
| 중계 주소 | `next.config.ts`에서 `API_URL`을 읽고 기본값은 `http://localhost:8080` | 빌드할 때 값이 고정되므로 ③의 Compose에서는 빌드 인자로 넘긴다 |

이 문서에서 하지 않는 것: 관리자 화면(②), 컨테이너 이미지와 README(③), 비밀번호 찾기, 회원 정보 수정, 다국어와 다중 통화, 어두운 화면. 장바구니는 로그인해야 쓸 수 있으므로 비회원의 선택을 보관하지 않는다.

백로그 확인: "API 문서에서 이름이 같은 타입이 서로 덮어쓰는 문제"를 Task 1에서 처리하고 지운다. 예시 데이터를 바꾸므로 "상품은 없고 같은 선수나 배지만 있을 때 예시 데이터 생성이 실패하는 문제"도 ③에서 Task 3으로 당겨 처리한다. 이미지 폴더 항목은 ③에서 한다.

### 미리 확인한 것 (2026-12-31, 임시 폴더의 Next.js 16.5.3)

- 중계를 거쳐 로그인, 내 정보 조회, 이미지, 로그아웃이 된다. CSRF 헤더 없이 로그인하면 403이다.
- 로그아웃하면 `XSRF-TOKEN` 쿠키도 사라진다. 다음 요청 전에 조회를 한 번 보내 다시 받아야 한다.
- 로그아웃 API는 Spring Security 필터가 처리해 API 문서에 없다. 타입 없이 호출한다.

## 화면

모양과 배치는 확정한 시안을 따른다. 시안은 Git에 없으므로 구현에 필요한 기준을 여기에 적는다.

- **머리글:** 로고, 가운데 검색창, 회원 이름, 장바구니와 항목 수. 아래 줄에 분류 메뉴. 주문 화면에서는 로고와 장바구니만 둔다.
- **크기:** 최대 폭 1600px. 버튼 높이 48px, 모서리는 각지게. 폭 900px 이하에서는 한 줄로 쌓고, 375px에서도 가로로 넘치지 않는다.
- **바닥글:** 본문과의 간격은 PC에서 최소 96px, 모바일에서 최소 64px. 내용이 짧으면 화면 아래에 둔다. 로그인과 가입 화면에는 없다.
- **움직임:** 맞춤 제작 창의 열기와 닫기, 버튼과 카드의 마우스 반응, 장바구니에 담은 알림, 결제 확인 중 표시. 움직임을 줄이도록 설정한 사용자에게는 끈다.

| 경로 | 화면 | 데이터를 불러오는 곳 |
|---|---|---|
| `/` | 배너 4개, 유니폼과 새로 나온 상품 | 서버 |
| `/products` | 왼쪽 필터(분류, 유니폼 종류, 사이즈), 정렬, 3열 상품, 페이지. 조건은 주소에 담는다 | 서버 |
| `/products/[id]` | 왼쪽 작은 이미지, 큰 이미지, 사이즈, 수량, 담기, 설명. 마킹할 수 있으면 맞춤 제작 창 | 서버(담기는 브라우저) |
| `/login`, `/signup` | 왼쪽 입력, 오른쪽 파란 바탕과 로고 | 브라우저 |
| `/cart` | 왼쪽 항목, 오른쪽 주문 요약(정가 합계, 할인, 상품 금액) | 브라우저 |
| `/checkout` | 배송지, 배송비와 항목, 테스트 카드, 동의, 결제. 오른쪽 주문 요약 | 브라우저 |
| `/account` | 주문 내역, 배송지, 회원 정보 카드 | 브라우저 |
| `/account/addresses`, `/new`, `/[id]` | 배송지 카드, 추가, 수정 | 브라우저 |
| `/orders`, `/orders/[orderNumber]` | 주문 목록, 상세, 이어서 결제, 취소 | 브라우저 |

맞춤 제작 창은 왼쪽에 미리보기, 오른쪽에 이름과 번호(선수, 직접 입력, 없음), 배지, 총 금액, 취소 불가 안내, 담기 버튼을 둔다. 상품 상세에서 고른 사이즈와 수량을 그대로 쓴다.

### 문구

영국식 영어를 쓴다. 시안의 한국어 문구는 구현할 때 아래와 같은 말투의 영어로 바꾼다.

| 대상 | 표시 |
|---|---|
| 분류 | `KIT` Kits, `TRAINING` Training, `MEN` Men, `WOMEN` Women, `KIDS` Kids, `RETRO` Retro, `ACCESSORY` Accessories, `CLEARANCE` Clearance |
| 유니폼 종류 | `HOME` Home, `AWAY` Away, `THIRD` Third, `GOALKEEPER` Goalkeeper |
| 사이즈 | `XXL` 2XL ~ `XXXXXL` 5XL, `AGE_7_8` 7-8 Years(나머지 나이도 같은 형식), `ONE_SIZE` One Size, 그 밖은 그대로 |
| 정렬 | `LATEST` Newest, `PRICE_ASC` Price: Low to High, `PRICE_DESC` Price: High to Low |
| 주문 상태 | `PENDING_PAYMENT` Awaiting Payment, `PAYMENT_CONFIRMING` Confirming Payment, `PAID` Paid, `PREPARING` Preparing, `MARKING` Customising, `SHIPPED` Shipped, `DELIVERED` Delivered, `PAYMENT_FAILED` Payment Failed, `CANCELLED` Cancelled, `EXPIRED` Expired |
| 테스트 카드 | `tok_approve` Approved, `tok_decline` Declined, `tok_response_lost` Approved, response lost, `tok_duplicate_notification` Duplicate notification, `tok_refund_fail` Refund fails, `tok_amount_mismatch` Amount mismatch, `tok_late_approval` Late approval |
| 버튼 | Add to Cart, Customise, Checkout, Pay £111.95, Cancel Order, Continue Shopping, Sign In, Register, Sign Out |
| 관세 안내 | Orders shipped outside the UK may be subject to customs charges, payable by the recipient. |
| 취소 불가 안내 | Customised items cannot be cancelled after payment. |
| 취소 불가 동의 | I understand that customised items cannot be cancelled after payment. |
| 바닥글 안내 | This is a fictional store built as a portfolio project. No real payments or deliveries are made. |

오류는 백엔드가 보낸 `detail`을 그대로 보여준다. 입력 오류는 `errors[].field`에 맞는 칸 아래에 보여준다. 응답을 받지 못했거나 형식이 다르면 `Something went wrong. Please try again.`을 보여준다.

## Global Constraints

- 금액은 펜스 정수로 받고 화면에서만 `£1,234.56` 형식으로 바꾼다. 장바구니부터는 서버가 계산한 금액만 쓴다. 상품 상세의 예상 금액만 화면에서 더한다.
- 상태를 바꾸는 요청에는 `XSRF-TOKEN` 쿠키 값을 `X-XSRF-TOKEN` 헤더로 보낸다.
- `packages/api-client`의 `openapi.json`과 `schema.d.ts`는 생성 파일이다. 손으로 고치지 않는다.
- 관리자 API는 고객 화면에서 호출하지 않는다.
- 에버튼의 로고와 사진, 그것을 고친 이미지는 커밋하지 않는다. README 등에 넣는 화면 캡처도 대체 이미지로 찍는다. 선수와 배지는 레퍼런스의 이름을 쓰되, Premier League는 Reimerp League로 바꿔 쓴다(Task 5에서 변경).
- 화면을 만드는 Task(3~6)는 커밋을 승인받기 전에 실제 화면을 띄워 사용자가 위치와 움직임을 확인하고, 고칠 점을 반영한다.
- 입력에는 라벨을 붙이고, 오류는 `role="alert"`로 알린다. E2E 테스트는 역할과 라벨로 요소를 찾는다.
- 패키지 버전은 위 Tech Stack의 값으로 고정하고 `package-lock.json`을 커밋한다.
- 커밋과 병합은 `CLAUDE.md`를 따라 제목과 메시지를 먼저 승인받는다. 각 Task의 커밋에 `docs/progress.md` 갱신을 함께 담는다.

## Review Focus

1. 주문 응답을 받지 못한 뒤 배송지를 바꿔 다시 주문: 이전 배송지의 주문이 돌아오지 않고 새 배송지로 주문됨 (Task 6)
2. 주문 화면을 보는 동안 가격이 바뀜: 새 총액을 보여주고 다시 확인받으며, 자동으로 주문하지 않음 (Task 6)
3. 화면을 켜둔 채 세션이 끝남: 다음 요청에서 로그인 화면으로 가고, 로그인하면 원래 화면으로 돌아옴 (Task 4)
4. `/login?next=https://evil.example` 같은 주소: 로그인 뒤 외부로 나가지 않고 홈으로 감 (Task 4)
5. `/products?category=FOO&page=-1`처럼 잘못된 주소: 오류 화면 대신 잘못된 조건만 빼고 보여줌 (Task 3)

## 파일 구조

```
apps/internal/client/
├─ package.json                 workspaces, 공통 명령
├─ packages/api-client/         @notrevefc/api-client
│  ├─ openapi.json              생성 파일
│  └─ src/{schema.d.ts, index.ts}
└─ apps/web/                    @notrevefc/web
   ├─ next.config.ts            중계 설정
   ├─ public/brand/             직접 그린 로고, 배너, 유니폼 뒷면
   ├─ public/local/             로컬 전용 이미지 (Git 제외)
   ├─ e2e/                      Playwright 테스트
   └─ src/
      ├─ app/                   경로별 화면
      ├─ components/            여러 화면이 함께 쓰는 요소
      ├─ features/              catalog, member, cart, order
      └─ lib/                   api, errors, format, labels
```

`features/<업무>`에는 그 업무의 컴포넌트, TanStack Query 훅, 순수 함수를 둔다. 순수 함수의 테스트는 옆에 `*.test.ts`로 둔다.

---

### Task 1: API 문서 타입 정리

**브랜치:** `feature/api-docs-schema`

**Files** (`apps/internal/service/apps/api/src/` 아래):
- Modify: `cart/web/CartController.java`, `catalog/web/{BadgeAdminController,PlayerAdminController,ProductController}.java`, `common/OpenApiConfig.java`, `application-local.yaml`, 값이 없을 수 있는 필드를 가진 응답 타입, `docs/backlog.md`
- Test: `ApiDocsTest.java`

**Interfaces:**
- 이름 변경. JSON 형태는 바꾸지 않는다.

| 위치 | 이전 | 이후 |
|---|---|---|
| `CartController` | `AddRequest`, `MarkingResponse`, `BadgeResponse` | `CartItemAddRequest`, `CartMarkingResponse`, `CartBadgeResponse` |
| `BadgeAdminController` | `AddRequest`, `ChangeRequest` | `BadgeAddRequest`, `BadgeChangeRequest` |
| `PlayerAdminController` | `AddRequest`, `ChangeRequest` | `PlayerAddRequest`, `PlayerChangeRequest` |
| `ProductController` | `MarkingResponse` | `MarkingOptionResponse` |

- 응답 타입(이름이 `Response`로 끝나는 스키마와 그 안에서 참조하는 스키마)의 모든 필드는 `required`다. 값이 없을 수 있는 필드는 JSpecify `@Nullable`을 붙이고 문서에서 `null`을 허용한다. 요청 타입은 지금의 검증 애너테이션을 그대로 따른다.
- 요청과 응답이 함께 쓰는 타입은 응답 기준으로 바꾸지 않는다. 있으면 멈추고 묻는다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `요청과_응답_타입의_이름이_겹치지_않는다` | 업무 모듈의 `web` 패키지에서 이름이 `Request`나 `Response`로 끝나는 타입의 단순 이름이 모두 다름. 결제사와 통신하는 `payment.gateway`의 타입은 API 문서에 나오지 않으므로 뺀다 |
| `응답의_모든_필드는_필수다` | `ListedProductResponse.required`에 필드 6개가 모두 있음. `OrderResponse`가 참조하는 `AddressDetails`도 같음 |
| `값이_없을_수_있는_필드는_null을_허용한다` | `ListedProductResponse.salePrice`의 `type`에 `integer`와 `null`, `ProductResponse.marking`은 `MarkingOptionResponse` 참조와 `null` 중 하나. `price`는 `null`을 허용하지 않음 |
| `요청의_선택_필드는_필수가_아니다` | `CartItemAddRequest.required`가 `variantId`, `quantity`뿐임 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*ApiDocsTest'` → 새 테스트 FAIL
- [x] **Step 3: 구현한다.** 필수 여부는 `OpenApiConfig`의 `OpenApiCustomizer`에서, `null` 허용은 springdoc 설정 `java-nullable-property-customizer`로 처리하고, 응답 타입마다 `@Schema`를 붙이지 않는다. 자바독의 `{@code null}` 설명과 도메인의 `null` 가능 여부를 대조해 `@Nullable`을 붙인다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `fix(api): API 문서의 타입 이름 충돌과 응답 형태 수정` 후 병합

### Task 2: 사용자에게 보이는 백엔드 문구를 영어로 변경

**브랜치:** `feature/english-messages`

**Files** (`apps/internal/service/apps/api/src/` 아래):
- Modify: `ErrorCode`를 구현한 파일 7개, 검증 문구가 있는 컨트롤러와 `PageQuery`, `MarkingChoice`, `Season`, 상태와 재고의 변경 사유를 적는 서비스, `OrderEmailContent.java`, `LocalCatalogSeeder.java`, `LocalMemberSeeder.java`
- Modify: 1-4 ② 계획의 메일 문구
- Test: `UserMessageTest.java`(새로 작성), `OrderEmailContentTest.java`, 한국어 문구를 확인하는 기존 테스트

**Interfaces:**
- 오류 `code`, 상태 코드, 필드 이름은 바꾸지 않는다. 문구만 바꾼다.
- 저장되는 사유: `Cancelled by customer`, `Replaced by a new order`, `Payment time expired`, `Payment requested`, `Paid`, `Preparing`, `Customising`, `Shipped`, `Delivered`, `Out of stock`, `Approved amount mismatch`, `Payment result not confirmed in time`, `Payment declined`, `No payment record`, `Late approval of a failed payment`, `Reserved for order`, `Sample data`
- 메일 제목: `[Notreve FC] Your order is confirmed (261230-7K3M9QXA)`, `… Your order has been shipped (…)`, `… Your order has been cancelled (…)`
- 확정 본문. 발송과 취소 본문도 지금의 줄 순서를 지키고, 각각 `Carrier:`, `Tracking number:`와 `Reason:`, `Your payment will be refunded in full to your original payment method.`를 쓴다.

```
Thank you for your order.

Order number: 261230-7K3M9QXA
- 2026-27 Home Replica Shirt / M / PICKFORD 1 / Reimerp League Player / Qty 1 / £62.00
Shipping: £4.95
Total: £66.95
```

- 이미 적용한 Flyway 파일은 고치지 않는다. 로컬 DB에 저장된 한국어 상품과 이력은 그대로 남으므로, 새 예시 데이터를 보려면 DB를 새로 만들어야 한다. 데이터가 지워지므로 실행하기 전에 사용자에게 묻는다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `오류_문구에_한글이_없다` | 모든 `ErrorCode` 구현의 `message()` |
| `검증_문구에_한글이_없다` | `com.notrevefc.store`의 요청 타입에 붙은 검증 애너테이션의 `message` 전체 |
| `입력_오류를_영어로_알린다` | 빈 이름으로 가입 → `errors`의 `name`이 `Please enter your name.` |
| `OrderEmailContentTest` | 세 메일의 제목과 본문 전체 |
| 기존 상태 이력과 재고 이력 테스트 | 위 사유 |
| `예시_상품은_영어로_쓴다` (`LocalCatalogSeederTest`) | 예시 상품의 이름과 설명에 한글이 없음 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*UserMessageTest' --tests '*OrderEmailContentTest'` → FAIL
- [x] **Step 3: 구현한다.** 상품명은 Task 3에서 새로 정하므로 여기서는 기존 상품의 이름과 설명만 영어로 바꾼다. 테스트가 직접 만드는 상품명은 고치지 않는다. 한글이 깨지지 않는지 보는 `SmtpEmailSenderTest`도 그대로 둔다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(api): 사용자에게 보이는 문구를 영어로 변경` 후 병합

### Task 3: 프론트엔드 기반과 상품 둘러보기

**브랜치:** `feature/web-catalog`

**Files:**
- Create: `apps/internal/client/package.json`, `packages/api-client/*`, `apps/web/`의 설정 파일, `src/app/{layout,page,error,not-found}.tsx`, `src/app/products/page.tsx`, `src/app/products/[id]/page.tsx`, `src/features/catalog/*`, `src/lib/{api-server,format,labels}.ts`, `e2e/browse.spec.ts`
- Modify: `.github/workflows/ci.yml`, `.gitignore`(Playwright 결과, `public/local/`), `LocalCatalogSeeder.java`, `SampleImage.java`, `application-local.yaml`, `docs/backlog.md`
- Test: `LocalCatalogSeederTest.java`, `format.test.ts`, `product-search.test.ts`, `brand-image.test.ts`, `e2e/browse.spec.ts`

**Interfaces:**
- `@notrevefc/api-client`: `paths`, `components` 타입과 `createApiClient(options: { baseUrl: string; fetch?: typeof fetch })`
- `serverApi`(`lib/api-server.ts`): `API_URL`로 직접 호출하고 `cache: 'no-store'`를 쓴다. 쿠키를 보내지 않는다.
- `formatPrice(pence: number): string`, `formatDateTime(iso: string, timeZone?: string): string`(`31 Dec 2026, 19:17` 형식, 기본값은 브라우저의 시간대)
- `labels.ts`: `categoryLabel`, `kitTypeLabel`, `sizeLabel`, `sortLabel`, `orderStatusLabel`. 모두 API의 열거형 전체를 다루는 `Record`라서 값이 늘면 컴파일이 실패한다.
- `parseProductSearch(params: Record<string, string | string[] | undefined>): ProductSearch`, `toQueryString(search: ProductSearch): string`. `ProductSearch`는 `{ category?, size?, kitType?, q?, sort, page, pageSize }`이고 `page`는 0부터 시작한다. 주소의 `page`는 1부터 시작한다.
- `brandImage(name: BrandImageName): string`(서버 전용): `public/local/`에 같은 이름의 파일이 있으면 그 경로, 없으면 `public/brand/`의 경로. 이름은 `emblem`, `wordmark`(로고 옆 문구), `banner-1`, `banner-3`, `banner-4`, `banner-5`, `back-home`, `back-away`, `back-third`, `back-goalkeeper`
- 로컬 이미지 준비: `docs/ui-references/`의 `emblem.png`, `wordmark.png`와 배너 4장, `docs/product-image/*-shirt/`의 `*-back-for-number.png` 4장을 위 이름으로 `public/local/`에 복사한다. 복사 방법은 `docs/progress.md`의 "로컬 실행"에 적는다.
- 예시 사진 폴더: `store.sample-images.directory`. `local`의 기본값은 저장소의 `docs/product-image`이고, 폴더나 상품의 사진이 없으면 `SampleImage`로 그린다. 상품마다 `thumbnail`, `front`, `back`, `emblem`, `neckline`, `back-neckline`, `side`, `waistband` 순서로 있는 것만 등록하고 `back-for-number`는 뺀다. `local` 프로필을 쓰는 테스트는 폴더를 직접 지정해 컴퓨터에 사진이 있는지에 따라 결과가 달라지지 않게 한다.
- 예시 상품 20개. 아래 12개를 앞에 둔다. 이름은 `2026-27 Home Replica Shirt`, `2026-27 Home Shorts`, `2026-27 Home Socks` 형식이고 골키퍼 유니폼은 `2026-27 Goalkeeper Shirt`다. 기존 상품 중 `2026-27 Home Replica Shirt - Womens`, `2026-27 Home Replica Shirt - Kids`, `Training T-Shirt`, `Training T-Shirt - Womens`(판매 중지), `1986 Retro Home Shirt`(품절), `Classic Scarf`, `2025-26 Training T-Shirt`(할인), `Club Mug`(준비 중)를 남긴다.

| 상품 | 홈 | 원정 | 서드 | 골키퍼 | 사이즈 | 마킹과 배지 |
|---|---|---|---|---|---|---|
| 유니폼 | £80.00, 할인가 £40.00 | £80.00, `S`·`M` 품절 | £80.00, 할인가 £56.00 | £85.00 | S~XXL | 가능 |
| 반바지 | £35.00 | £35.00, 전체 품절 | £35.00 | £35.00 | S~XXL | 불가 |
| 양말 | £15.00 | £15.00 | £15.00 | £15.00 | 단일 사이즈 | 불가 |

세 종류 모두 분류는 `KIT`과 `MEN`이고 시즌 `2026-27`과 유니폼 종류를 넣는다. 반바지와 양말은 마킹 금액을 비우고 배지를 연결하지 않는다.

- 구현하면서 정한 것: 목록은 한 페이지에 기본 12개를 보여주고 12, 24, 36, 60개 중에서 고른다(주소의 `pageSize`). 배너는 상품이 있는 분류로 연결한다(할인 → Clearance, 선물 배너 → Training과 Accessories, 협업 배너 → Men, 레트로 배너 → Retro). 머리글의 로그인과 장바구니는 화면이 생기는 Task 4와 5에서 넣는다. `openapi.json`에는 실행한 곳마다 다른 서버 주소를 넣지 않는다.
- 화면 확인에서 정한 것: 선택 상자는 모두 `components/select.tsx`를 쓴다. 기본 `<select>`를 CSS(`appearance: base-select`)로 꾸미며, 지원하지 않는 브라우저에서는 펼친 목록만 기본 모양으로 나온다. 옆으로 넘기는 목록은 `components/drag-scroll-list.tsx`를 써서 스크롤바를 숨기고 마우스로 끌 수 있게 한다.
- 루트 명령: `npm run dev`, `build`, `start`, `lint`, `typecheck`, `test`, `test:e2e`, `api:generate`(`http://localhost:8080/v3/api-docs`를 받아 두 생성 파일을 갱신)

- [x] **Step 1:** 워크스페이스와 설정을 만들고 스토어를 띄워 `npm run api:generate`를 실행한다. → `schema.d.ts`의 `ListedProductResponse`에 `price: number`, `salePrice: number | null`
- [x] **Step 2: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `formatPrice` | `5` → `£0.05`, `8000` → `£80.00`, `100000` → `£1,000.00` |
| `parseProductSearch` | `category=KIT&page=2` → `KIT`, `page` 1. `category=FOO`, `page=-1`, `page=abc`, 51자 검색어, 같은 이름이 두 번 온 값은 무시하고 기본값 |
| `toQueryString` | 기본값은 주소에서 빠지고, 다시 읽으면 같은 조건 |
| `LocalCatalogSeederTest` | 사진 폴더가 있을 때와 없을 때 모두 20개(판매 중 18, 준비 중 1, 판매 중지 1), 전체 품절 2개, 유니폼 6개에만 마킹과 배지 두 종류. 선수와 배지가 이미 있으면 그것을 쓰고 성공. 두 번 실행해도 그대로 |
| `brandImage` | 로컬 파일이 있으면 그 경로, 없으면 대체 이미지 |
| E2E `분류와_정렬로_상품을_찾는다` | 홈 → Kits → Price: Low to High → 첫 상품이 `£15.00`이고 가격이 줄지 않음 |
| E2E `검색한_상품의_상세를_본다` | `scarf` 검색 → `Classic Scarf` 상세 → `£15.00`, `One Size` |
| E2E `할인가와_품절을_보여준다` | `2025-26 Training T-Shirt`에 `£15.00`과 정가 `£30.00`, `1986 Retro Home Shirt`에 `Sold Out` |
| E2E `잘못된_주소도_목록을_보여준다` | `/products?category=FOO&page=-1` → 상품이 보임. 결과가 없는 검색은 `No products found.` |
| E2E `없는_상품은_404다` | `/products/999999`와 `/products/abc` → 404 화면 |
| E2E `조건을_바꾸면_첫_페이지로_간다` | 2페이지에서 `Away`를 고르면 주소에서 `page`가 빠짐 |
| E2E `가로_목록을_마우스로_끌어도_상품이_열리지_않는다` | 끈 만큼 넘어가고 화면은 그대로. 그 뒤에 누르면 상품이 열림 |
| E2E `한_페이지에_보여줄_개수를_고른다` | 2페이지에서 24개를 고르면 첫 페이지로 가서 `1 - 18 of 18`. 정렬을 바꿔도 24개 유지 |
| E2E `모바일에서_가로로_넘치지_않는다` | 폭 375px의 홈, 목록, 검색 결과 |

- [x] **Step 3:** `npm test`와 `npm run test:e2e` → FAIL
- [x] **Step 4: 구현한다.** 조건은 링크와 GET 폼으로 바꿔 자바스크립트 없이도 동작하게 한다. 조건을 바꾸면 첫 페이지로 간다. 백엔드가 꺼져 있으면 `error.tsx`가 다시 시도 버튼을 보여준다. 이 Task의 상세 화면에는 담기 버튼을 두지 않는다. 대체 이미지는 에버튼의 도안을 따라 그리지 않는다.
- [x] **Step 5: CI에 작업 2개를 더한다.**
  - `client`: Node 26, `npm ci` → `lint`, `typecheck`, `test`, `build`
  - `e2e`: Compose로 MySQL과 Mailpit을 띄우고 두 서버의 `bootJar`를 `local`로 실행한 뒤, `api:generate` 후 `git diff --exit-code`로 생성 파일이 최신인지 확인하고 Playwright(Chromium)를 실행한다. 실패하면 Playwright 보고서와 서버 로그를 올린다.
- [x] **Step 6:** `npm run lint`, `typecheck`, `test`, `build`, `test:e2e` → 모두 성공
- [x] **Step 7: 커밋** `feat(catalog): 예시 상품을 20개로 늘리고 로컬 사진 사용`, `build(web): Next.js 워크스페이스와 API 타입 생성 추가`, `feat(web): 홈과 상품 목록, 상세 화면 추가`, `ci: 프론트엔드 검사와 E2E 테스트 추가` 후 병합

### Task 4: 로그인, 가입, 배송지

**브랜치:** `feature/web-member`

**Files:**
- Create: `src/lib/{api-browser,errors}.ts`, `src/app/providers.tsx`, `src/app/{login,signup}/page.tsx`, `src/app/account/page.tsx`, `src/app/account/addresses/{page,new/page,[id]/page}.tsx`, `src/features/member/*`, `src/components/{field,error-message,loading,site-frame}.tsx`, `e2e/{member.spec,support}.ts`
- Modify: `src/app/layout.tsx`, `src/components/site-header.tsx`
- Test: `api-browser.test.ts`, `errors.test.ts`, `next-path.test.ts`, `countries.test.ts`, `e2e/member.spec.ts`

**Interfaces:**
- `browserApi`(`lib/api-browser.ts`): 상태를 바꾸는 요청에 CSRF 헤더를 넣는다. 쿠키가 없으면 `GET /api/members/me`를 먼저 한 번 보낸다. 성공이 아닌 응답은 `ApiError`로 던진다.
- `class ApiError extends Error { status: number; code: string | null; fieldErrors: Record<string, string>; properties: Record<string, unknown> }`. 응답을 받지 못하면 `status`는 0, `code`는 `null`
- `safeNextPath(value: string | null): string`: 이 사이트 안의 경로만 돌려주고 나머지는 `/`
- `useMember()`: `{ member: MemberResponse | null, isPending, error, refetch }`. 401이면 `null`. 서버 오류로 확인하지 못했으면 `error`가 있고, 로그인 화면으로 보내지 않는다.
- `<RequireLogin>`: 로그인하지 않았으면 `/login?next=<현재 경로와 조건>`으로 보낸다. 화면을 쓰는 중에 `LOGIN_REQUIRED`가 오면 회원 정보를 비워 같은 곳으로 보낸다.
- `<AddressForm>`: 추가와 수정 화면에서 쓴다. 저장하면 `safeNextPath(next)`로 가고, `next`가 없으면 배송지 목록으로 간다. 주문 화면에서는 `/account/addresses/new?next=/checkout`으로 연다.
- 국가 목록: ISO 3166-1 두 글자 코드를 `features/member/countries.ts`에 두고 이름은 `Intl.DisplayNames('en-GB')`로 만든다. 영국과 대한민국을 맨 위에 둔다.
- E2E `support.ts`: `signUpAndLogin(page)`는 매번 새 이메일로 가입해 테스트끼리 장바구니와 주문이 섞이지 않게 한다. `addAddress(page, countryCode)`

- 구현하면서 정한 것: 머리글과 바닥글은 `components/site-frame.tsx`가 경로를 보고 로그인과 가입 화면에서만 뺀다. 입력 검사는 백엔드에만 두고 브라우저의 검사는 끈다. 로그아웃하면 `RequireLogin`이 로그인 화면으로 보낸다. 가입은 됐지만 이어진 로그인이 실패하면 로그인 화면으로 간다. 주문 내역 카드는 화면이 생기는 Task 6에서 넣는다. 로그인 화면의 무늬는 에버튼의 도안 대신 단순한 물결선으로 그렸다. 로그인 칸은 레퍼런스처럼 아이콘과 안내 문구를 쓴다. 이메일로 로그인하므로 `Username` 대신 `Email`로 적는다. 아이콘은 `lucide-react`를 쓴다. 가입 칸은 라벨을 칸 위에 두고 앞에 주황색 `*`를 붙인다. 비밀번호 확인은 화면에서만 비교하고 백엔드로 보내지 않는다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `safeNextPath` | `/orders?page=2` 유지. `https://evil.example`, `//evil.example`, `/\evil.example`, `javascript:alert(1)`, `null` → `/` |
| `ApiError` 변환 | `errors`가 칸별 문구가 됨, `totalAmount` 같은 값은 `properties`에 남음, HTML 응답과 네트워크 오류는 공통 문구 |
| `browserApi` | 쿠키가 있으면 헤더로 보냄. 없으면 조회를 한 번 보낸 뒤 보냄. GET에는 넣지 않음 |
| E2E `가입하고_로그인한다` | 가입 → 자동 로그인 → 이름 표시 → 로그아웃 → 같은 화면에서 다시 로그인 |
| E2E `입력_오류를_칸_아래에_보여준다` | 짧은 비밀번호, 이미 가입한 이메일, 틀린 비밀번호의 문구 |
| E2E `비밀번호_확인이_다르면_가입하지_않는다` | 확인 칸 아래에 `Passwords do not match.`, 요청을 보내지 않음. 고치면 가입됨 |
| E2E `로그인하면_원래_화면으로_돌아온다` | `/account/addresses` → 로그인 → `/account/addresses`. `next`가 외부 주소면 홈 |
| E2E `세션이_끝나면_로그인_화면으로_간다` | 배송지 화면에서 `SESSION` 쿠키를 지우고 저장 → 로그인 화면, 로그인 뒤 돌아옴 |
| E2E `배송지를_관리한다` | 추가, 수정, 기본 배송지 변경, 삭제 |
| E2E `다른_회원으로_로그인하면_이전_회원의_배송지가_남지_않는다` | 로그아웃하고 다른 회원으로 로그인 → 새 응답이 오기 전에도 이전 배송지가 보이지 않음 |
| E2E `없는_배송지는_찾을_수_없다고_알린다` | 없는 번호의 수정 화면 → `Address not found.` |
| E2E `회원_화면이_모바일에서_가로로_넘치지_않는다` | 폭 375px의 로그인, 가입, 회원 화면과 긴 이름의 배송지 |

- [x] **Step 2:** `npm test`와 `npm run test:e2e -- member` → FAIL
- [x] **Step 3: 구현한다.** 가입 API는 로그인까지 하지 않으므로 이어서 로그인을 호출한다. 로그인과 로그아웃 때 TanStack Query의 저장 내용을 모두 비워 이전 회원의 정보가 남지 않게 한다.
- [x] **Step 4:** 같은 명령과 `lint`, `typecheck`, `build` → 성공
- [x] **Step 5: 커밋** `feat(web): 로그인, 가입, 배송지 화면 추가` 후 병합

### Task 5: 마킹 선택과 장바구니

**브랜치:** `feature/web-cart`

**Files:**
- Create: `src/features/catalog/{PurchaseForm.tsx,CustomiseDialog.tsx,purchase.ts}`, `src/features/cart/*`, `src/app/cart/page.tsx`, `e2e/cart.spec.ts`
- Modify: `src/app/products/[id]/page.tsx`, `src/app/layout.tsx`(항목 수), `e2e/support.ts`
- Test: `purchase.test.ts`, `e2e/cart.spec.ts`

**Interfaces:**
- `type MarkingInput = { kind: 'none' } | { kind: 'player'; playerId: number | null } | { kind: 'custom'; name: string; number: string }`
- `estimateAmount(product: ProductResponse, selection: { marking: MarkingInput; badgeId: number | null; quantity: number }): number`: (할인가 또는 정가 + 마킹 + 배지) × 수량
- `toCartItemRequest(...)`: `CartItemAddRequest`. 선수는 `{ playerId }`만, 직접 입력은 `{ name, number }`만 보낸다.
- `useCart()`: 로그인했을 때만 조회한다.
- E2E `addToCart(page, { product, size, marking?, badge? })`

- 구현하면서 정한 것: 파일 이름은 기존 코드처럼 `purchase-form.tsx` 형식으로 쓴다. 담기 전에 로그인 여부를 따로 확인하지 않고, `LOGIN_REQUIRED` 응답을 받으면 로그인 화면으로 보낸다. 사이즈를 골라야 담거나 맞춤 제작 창을 열 수 있고, 사이즈가 하나뿐이면 미리 고른다. 맞춤 제작 창은 레퍼런스처럼 `Players`에서 선수를 고르지 않은 상태로 열고, 그대로 담으면 백엔드의 오류를 보여준다. 정가 합계와 할인은 장바구니 API가 주지 않아 항목의 정가와 할인가로 `features/cart/summary.ts`에서 구하고, 낼 금액은 API의 값을 그대로 쓴다. 미리보기의 글자색은 유니폼 종류별로 다르고, 이름은 레퍼런스처럼 번호를 감싸는 원을 따라 쓴다. 유니폼 글꼴처럼 좁게 보이도록 `name-arc.ts`가 글자마다 폭을 줄여 놓는다. 고른 배지의 로고는 유니폼 오른쪽 아래에 보여준다. 상품 API에 배지 이미지가 없어 배지 이름으로 로고를 찾으므로, 관리자가 새로 만든 배지는 로고 없이 이름만 고른다. 주문하기 버튼이 여는 `/checkout`은 Task 6에서 만든다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `estimateAmount` | 정가 8000, 마킹 1500, 배지 700, 2개 → `20400`. 할인가 4000이면 `12400`. 배지만 고른 경우 |
| `toCartItemRequest` | 마킹 없음, 선수, 직접 입력 각각의 형태. 소문자 이름은 대문자로 바꿈 |
| E2E `마킹과_배지를_골라_담는다` | 홈 유니폼에 `PICKFORD 1`과 `Reimerp League Player` → 미리보기에 이름과 번호, 장바구니에 `£62.00`, 항목 수 1 |
| E2E `직접_입력이_잘못되면_알려준다` | 이름에 한글, 번호 100 → 칸 아래 문구, 담기지 않음 |
| E2E `맞춤_제작_창을_키보드로_쓴다` | 열면 창 안으로 초점 이동, `Esc`로 닫으면 열었던 버튼으로 돌아옴 |
| E2E `수량을_바꾸고_삭제한다` | 1 → 3이면 금액이 3배, 삭제하면 `Your cart is empty.` |
| E2E `품절된_사이즈는_고를_수_없다` | 원정 유니폼의 `S`, `M`이 비활성 |
| E2E `로그인하지_않으면_로그인_화면으로_간다` | 담기 → 로그인 → 보던 상품으로 돌아옴 |
| E2E `직접_입력하는_이름은_12글자를_넘지_않는다` | 15글자를 입력하면 12글자만 남음 |
| E2E `선수_목록은_6명까지_보이고_스크롤된다` | 펼치면 6명까지 보이고, 스크롤해 마지막 선수를 고름 |
| E2E `고른_배지의_로고를_미리_보여준다` | 배지마다 맞는 로고, `No Badge`면 로고 없음 |
| E2E `사이즈를_고르지_않으면_알려준다` | 담기와 맞춤 제작 모두 `Please choose a size.` |
| E2E `마킹할_수_없는_상품에는_맞춤_제작이_없다` | 스카프에는 맞춤 제작 버튼이 없음 |
| E2E `판매하지_않는_항목은_삭제만_할_수_있다` | 응답의 `onSale`을 거짓으로 바꿈 → 안내 문구, 수량 칸 없음, 주문하기 비활성, 삭제 가능 |
| E2E `구매_화면이_모바일에서_가로로_넘치지_않는다` | 폭 375px의 상품 상세, 맞춤 제작 창, 장바구니 |
| `layOutName` | 이름을 가운데로 맞춰 펼침, 넓은 글자에 자리를 더 줌, 긴 이름은 정해진 각도 안에 들어감 |
| `cartSummary` | 할인 전 합계와 할인 금액, 살 수 없는 항목은 제외 |

- [x] **Step 2:** `npm test`와 `npm run test:e2e -- cart` → FAIL
- [x] **Step 3: 구현한다.** `onSale`이 거짓인 항목은 `This item is no longer available.`를 붙이고 삭제만 할 수 있게 한다. 이때 주문하기 버튼은 끈다. 상품에 마킹과 배지가 모두 없으면 맞춤 제작 버튼을 보이지 않는다. 창은 `<dialog>`로 만든다.
- [x] **Step 4:** 같은 명령과 `lint`, `typecheck`, `build` → 성공
- [x] **Step 5: 커밋** `feat(web): 마킹 선택과 장바구니 화면 추가` 후 병합

### Task 6: 주문, 결제, 주문 내역

**브랜치:** `feature/web-order`

**Files:**
- Create: `src/app/checkout/page.tsx`, `src/app/orders/page.tsx`, `src/app/orders/[orderNumber]/page.tsx`, `src/features/order/*`, `e2e/order.spec.ts`
- Modify: `docs/progress.md`(로컬 실행 방법), `docs/backlog.md`(새로 미룬 것이 있으면)
- Test: `order-rules.test.ts`, `idempotency.test.ts`, `e2e/order.spec.ts`

**Interfaces:**
- `createKeyHolder(newKey?: () => string): { keyFor(content: OrderContent): string }`. `OrderContent`는 `{ addressId, expectedTotal, customisationAgreed, cartItems: { id, quantity }[] }`다. 내용이 같으면 같은 키, 하나라도 바뀌면 새 키를 돌려준다. 기본 키는 `crypto.randomUUID()`
- `canPay(order)`: `PENDING_PAYMENT`일 때만
- `canCancel(order)`: `PENDING_PAYMENT`이거나, `PAID`·`PREPARING`이면서 마킹과 배지가 없음. 버튼을 보일지만 정하고, 최종 판단은 서버가 한다.
- `remainingTime(expiresAt: string, now: Date): string`: `09:41`, 지났으면 `00:00`
- `testCards`: 문구 표의 토큰 7개. 응답 유실에는 `It takes a while to confirm the result.`, 늦은 승인에는 `Approved about 35 minutes later, after the order expires.`를 덧붙인다.

- 구현하면서 정한 것: 배송지를 추가하고 돌아오는 주소는 `/checkout?address=latest`이고, 이때는 기본 배송지 대신 마지막에 추가한 배송지를 고른다. 멱등 키는 직전 요청하고만 비교한다. 배송지를 바꿨다가 되돌렸을 때 이전 키를 다시 쓰면 그사이 취소된 주문이 돌아오기 때문이다. 만료 작업은 1분마다 돌므로, 남은 시간이 0이 된 뒤에도 결제 대기인 동안에는 3초마다 다시 조회한다(`pollingInterval`). 결제 중에는 장바구니가 먼저 비어도 주문 화면을 유지했다가 주문 상세로 간다. 주문 API로는 결제했던 주문인지 알 수 없어, 환불 안내는 그 화면에서 취소한 직후에만 보여준다. 상태마다 짧은 설명 문구(`features/order/messages.ts`)를 더했다. 주문 화면의 요약은 checkout API의 값만 쓰므로 할인 줄이 없다.

- 화면을 확인하며 사용자가 정한 것(2026-12-31): 주문 상세와 주문 목록의 왼쪽에 상품 사진을 둔다. 목록에는 첫 상품의 사진을 보여준다. 주문 응답의 `imageUrl`은 주문할 때 저장하지 않고 조회할 때 상품의 현재 대표 사진을 찾는다. 상품 사진이 바뀌면 지난 주문의 사진도 바뀐다. 주문할 때 저장하는 안은 관리자가 사진을 지우면 파일도 지워져 지난 주문의 사진이 깨지므로 고르지 않았다. 주문 상세의 배송지와 요약은 높이를 맞춘다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `상품의_현재_대표_사진을_보여준다` (백엔드) | 고객과 관리자의 주문 상세, 목록에 현재 사진. 사진을 바꾸거나 지운 뒤의 값 |
| `keyFor` | 같은 내용 → 같은 키. 배송지, 총액, 동의, 수량이 바뀌면 새 키 |
| `canCancel` | 상태 10가지 × 마킹 여부 |
| `remainingTime` | 9분 41초, 0초, 지난 시각 |
| E2E `마킹한_유니폼을_주문하고_결제한다` | 동의 전에는 결제 버튼이 비활성 → 정상 승인으로 결제 → 주문 상세에 `Paid`, 취소 버튼 없음, 장바구니 비어 있음, 주문 목록에 표시 |
| E2E `배송지에_따라_배송비가_바뀐다` | `GB` £4.95, `FR` £10.00, `KR` £15.00. 영국 밖이면 관세 안내 |
| E2E `주문_화면에서_배송지를_추가한다` | 배송지가 없는 회원 → 추가 → 바로 선택됨 |
| E2E `거절되면_장바구니가_남는다` | 승인 거절 → `Payment Failed`, 장바구니 그대로 |
| E2E `응답이_유실돼도_결제_완료가_된다` | 응답 유실 → `Confirming Payment` → 새로고침하지 않아도 `Paid` |
| E2E `결제한_주문을_취소한다` | 마킹 없는 상품 → 결제 → 확인 창 → `Cancelled`와 환불 안내 |
| E2E `나중에_이어서_결제한다` | 주문 생성 뒤 결제 요청만 끊음 → 주문 상세의 `Awaiting Payment`에서 카드를 골라 결제 |
| E2E `금액이_바뀌면_다시_확인받는다` | 주문 요청을 가로채 `ORDER_AMOUNT_CHANGED`로 응답 → 문구와 다시 불러온 금액, 자동으로 다시 주문하지 않음 |
| E2E `주문_응답을_받지_못하면_다시_시도한다` | 서버 처리 후 응답만 끊음 → 그대로 다시 누르면 같은 주문. 배송지를 바꿔 누르면 새 배송지의 주문 |
| E2E `다른_회원의_주문은_볼_수_없다` | 404 문구 |
| `pollingInterval` | 결제 확인 중이거나 시간이 지난 결제 대기일 때만 3초 |
| E2E `결제하는_동안_다른_탭에_다녀와도_주문_상세로_간다` | 결제 응답 전에 장바구니가 비어도 주문 상세로 이동 |
| E2E `결제_응답을_받지_못하면_주문을_다시_조회한다` | 서버 처리 후 응답만 끊음 → 오류 없이 `Paid` |
| E2E `결제하기_전에_취소한다` | `Cancelled`, 환불 안내 없음, 장바구니 그대로 |
| E2E `결제_시간이_지나면_만료를_알려준다` | 남은 시간이 0이 되면 새로고침 없이 `Expired` |
| E2E `재고가_모자란_항목을_알려준다`, `주문하는_사이_품절되면_항목에_표시한다` | 항목마다 `Not enough stock.` |
| E2E `빈_장바구니로는_주문할_수_없다` | 주문 화면과 주문 목록의 빈 화면 |
| E2E `주문_화면이_모바일에서_가로로_넘치지_않는다` | 폭 375px의 주문 화면, 주문 상세, 주문 목록 |

- [x] **Step 2:** `npm test`와 `npm run test:e2e -- order` → FAIL
- [x] **Step 3: 구현한다.**
  - 회원 화면(`features/member/account-home.tsx`)에 주문 내역 카드를 더한다.
  - 주문 화면은 기본 배송지를 먼저 고르고 `GET /api/checkout?addressId=`로 금액을 받는다. `orderable`이 거짓이면 항목마다 이유를 보여주고 결제 버튼을 끈다. 항목의 사진은 장바구니 API의 값을 `cartItemId`로 찾는다.
  - 결제 버튼을 누르면 주문을 만들고 이어서 결제를 요청한 뒤 결과와 상관없이 주문 상세로 간다. 주문을 만들지 못했으면 주문 화면에 남는다. 카드 선택은 주문 상세와 같은 컴포넌트를 쓴다.
  - `OUT_OF_STOCK`과 `CART_ITEM_NOT_ON_SALE`은 `cartItemIds`에 해당하는 항목에 표시한다.
  - 결제 버튼은 요청 중에 끈다. 결제 응답을 받지 못하면 실패로 보여주지 않고 주문을 다시 조회한다.
  - `PAYMENT_CONFIRMING`인 동안 3초마다 조회하고, 상태가 바뀌면 멈춘다. 남은 시간이 0이 되면 주문을 다시 조회한다.
  - 결제가 완료되면 장바구니를 다시 불러온다. 결제된 주문을 취소하면 `Your payment will be refunded in full to your original payment method.`를 보여준다.
- [x] **Step 4:** 같은 명령과 `lint`, `typecheck`, `build` → 성공
- [x] **Step 5: 화면을 직접 확인한다.** 예시 계정으로 홈부터 결제와 취소까지 진행하고, 폭 1280px과 375px의 화면을 캡처해 사용자에게 보여준다. http://localhost:8025 에서 확정과 취소 메일도 확인한다.
- [x] **Step 6: 커밋** `feat(order): 주문 응답에 상품 사진 추가`, `feat(web): 주문, 결제, 주문 내역 화면 추가` 후 병합하고 푸시. CI 성공 확인.

E2E는 예시 재고를 조금씩 쓴다. 로컬에서 여러 번 실행해 재고가 떨어지면 로컬 DB를 새로 만들어야 하며, 데이터가 지워지므로 사용자에게 먼저 묻는다.
