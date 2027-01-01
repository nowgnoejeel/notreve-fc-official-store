# 1-5 ② 관리자 화면 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 승인됨 (2027-01-01). 실행 방식은 직접 구현(`superpowers:executing-plans`)

**Goal:** 스토어 직원이 `/admin`에서 지금 할 일을 보고, 주문을 배송 완료까지 처리하고, 상품과 재고를 관리한다.

**Architecture:** 백엔드에는 모든 상품의 재고 목록 API 하나를 더하고, 상품과 주문의 관리자 목록에 필드를 더한다. 화면은 고객(`(store)`)과 관리자(`admin`)의 틀을 폴더로 나누고, 관리자 화면은 브라우저가 API를 호출한다. 업무 규칙은 백엔드에만 둔다.

**Tech Stack:** 지금 쓰는 것만 쓴다. Java 25, Spring Boot 4.2.1, JPA, MySQL 9.7, Testcontainers, Next.js 16.5.3, TanStack Query 5, Tailwind 4, Vitest, Playwright

**Spec:** `docs/superpowers/specs/2027-01-01-admin-web-design.md`

## 구현 방식으로 정한 것

| 항목 | 내용 | 이유 |
|---|---|---|
| 재고 조회 | `catalog`이 옵션 ID를 찾고, `Inventory.lowest`가 정렬·페이지·건수를 처리 | 설계 2장의 A안 |
| 없는 주소 | 안내 내용은 하나로 두고, 틀 밖의 없는 주소에서도 고객 틀을 씌운다 | 틀을 폴더로 옮기면 정해진 경로가 없는 404에서 머리글이 사라진다 |
| 페이지 이동 링크 | 똑같은 코드가 두 곳에 있으므로 `components/page-links.tsx`로 합치고 관리자 화면도 쓴다 | 세 번째 복사를 만들지 않는다 |
| E2E의 순서 | 고객 테스트(`store`)가 끝난 뒤 관리자 테스트(`admin`)를 실행한다 | 관리자가 상품을 판매하면 `1 - 24 of 28`처럼 전체 상품 수를 확인하는 고객 테스트가 실패한다 |
| E2E가 만든 상품 | 이름에 무작위 값을 넣고, 끝나면 판매를 중지한다 | 삭제 API가 없고, 다시 실행해도 고객 테스트의 상품 수가 맞아야 한다 |
| 환불 실패의 E2E | 확인 목록과 재시도의 응답을 흉내 낸다 | 실제로는 정해진 횟수를 모두 실패할 때까지 2시간 넘게 걸린다. 백엔드의 처리는 `PaymentReviewTest`가 검증한다 |
| 사진 올리기 | 기존 중계를 그대로 쓴다 | 2027-01-01에 확인했다. 4.9MB까지 전달되고, 5MB를 넘으면 `Files must be 5MB or smaller.`가 온다 |

백로그 확인: 이번에 처리할 항목은 없다.

## Global Constraints

- 화면과 오류 문구는 영국식 영어로, 주석과 테스트 이름은 한국어로 쓴다. 관리자 문구는 `src/features/admin/messages.ts`, 여러 화면이 쓰는 값의 이름은 `src/lib/labels.ts`에 둔다.
- 재고 부족의 기준은 판매 가능 수량 5개 이하이며 `src/features/admin/stock.ts`의 `LOW_STOCK = 5` 하나로 둔다.
- 기존 API는 필드를 더하기만 한다. 고객 API, DB 구조, 마이그레이션은 바꾸지 않고, 새 라이브러리와 캐시도 더하지 않는다.
- `catalog`은 `inventory`의 공개 서비스만 쓴다. `ModularityTest`가 통과해야 한다.
- API의 요청·응답 타입 이름은 백엔드 전체에서 겹치지 않아야 한다.
- `packages/api-client`의 `openapi.json`과 `schema.d.ts`는 `npm run api:generate`로만 바꾼다.
- 고객 화면의 주소, 모양, 기존 테스트는 그대로다.
- 모든 관리자 화면은 375px에서 가로로 넘치지 않는다. 표는 표 안에서만 움직인다.
- 화면을 만드는 Task는 커밋하기 전에 사용자가 직접 확인한다.
- 커밋과 병합은 메시지를 먼저 승인받고, 커밋마다 `docs/progress.md`를 함께 갱신한다.

## Review Focus

1. 다른 관리자가 먼저 처리한 주문의 버튼을 누름: 오류를 알리고 최신 상태와 그에 맞는 버튼을 보여줌 (Task 5)
2. 금액에 `19.999`, `1,000`, `£20`을 입력: 잘린 금액으로 저장하지 않고 그 칸에 오류를 보여줌 (Task 7)
3. 셔츠의 카테고리를 다른 것으로 바꿔 저장: 숨긴 시즌, 종류, 마킹 금액이 함께 전송돼 거절되지 않음 (Task 7)
4. 사진 여러 장 중 하나가 잘못된 파일: 나머지는 저장되고 실패한 파일의 이름과 이유를 알림 (Task 7)
5. 걸러진 목록의 마지막 줄을 처리해 그 페이지가 비거나, 없는 페이지의 주소로 들어옴: 빈 화면에 갇히지 않고 첫 페이지로 갈 수 있음 (Task 4)

## 파일 구조

백엔드의 기준 경로는 `apps/internal/service/apps/api/src`, 자바 파일은 그 아래 `main/java/com/notrevefc/store`다. 화면의 기준 경로는 `apps/internal/client/apps/web`이다.

| 파일 | 책임 |
|---|---|
| `inventory/VariantStock.java` | 옵션 ID와 재고. 다른 모듈에 공개한다 |
| `catalog/application/ProductStockService.java`, `catalog/web/ProductStockAdminController.java` | 모든 상품의 재고 목록 |
| `src/app/(store)/` | 고객 화면과 그 틀 |
| `src/app/admin/` | 관리자 화면의 경로. 내용은 `features/admin`에 둔다 |
| `src/features/admin/{admin-frame,require-admin,list,messages}` | 틀과 메뉴, 권한 확인, 목록이 함께 쓰는 부품, 문구 |
| `src/features/admin/{orders,stock,products,payment-reviews,settings}.ts` | 업무별 API 호출 |
| `src/features/admin/{dashboard,order-*,stock-*,product-*,payment-review-*,category-*,badge-*,player-*}.tsx` | 업무별 화면 |
| `e2e/admin/*.spec.ts` | 관리자 테스트 |

---

### Task 1: 모든 상품의 재고 목록 API

**브랜치:** `develop`에서 `feature/admin-web`을 만든다.

**Files:**
- Create: `inventory/VariantStock.java`, `catalog/application/ProductStockService.java`, `catalog/web/ProductStockAdminController.java`
- Modify: `inventory/Inventory.java`, `inventory/application/StockService.java`, `inventory/domain/StockRepository.java`, `catalog/application/ProductFilterQuery.java`
- Test: Create `catalog/ProductStockTest.java`

**Interfaces:**
- `record VariantStock(long variantId, StockLevel level)`
- `Inventory.lowest(Collection<Long> variantIds, @Nullable Integer maxAvailable, PageQuery page): Page<VariantStock>`. `onHand - reserved`, `variantId` 순
- `ProductFilterQuery.variantIds(Specification<Product>): List<Long>`
- `ProductStockService.list(@Nullable ProductStatus status, @Nullable String keyword, @Nullable Integer maxAvailable, PageQuery page): Page<ListedStock>`
- `GET /api/admin/stocks?status=&q=&maxAvailable=&page=&pageSize=` → `PageResponse<ListedStockResponse>`. `ListedStockResponse(long variantId, Size size, long productId, String productName, @Nullable String imageUrl, ProductStatus productStatus, int onHand, int reserved, int available)`
- `q`는 50자까지, `maxAvailable`은 0~10,000

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| `ProductStockTest` | 확인 |
|---|---|
| `판매_가능_수량이_적은_순으로_보여준다` | 실재고 10·선점 9, 실재고 3, 실재고 0인 옵션 → 0, 1, 3 순서. 수량이 같으면 옵션 ID 순 |
| `상태와_이름으로_거른다` | 준비 중, 판매 중, 판매 중지를 각각 거름. `%`는 글자 그대로 찾음. 조건이 없으면 모두 |
| `정한_수량_이하만_센다` | 0, 5, 6개 → `maxAvailable=5`이면 `totalCount` 2 |
| `나눠서_보여준다` | 옵션 5개를 `pageSize=2`로 나누면 3페이지에 1개, `totalCount` 5 |
| `맞는_상품이_없으면_빈_목록이다` | 없는 이름 → 200, `items` 빈 목록, `totalCount` 0 |
| `상품이_늘어도_쿼리_수가_같다` | 상품 2개와 20개일 때 같은 횟수. `ProductBrowseTest`의 방식을 따른다 |
| `잘못된_조건은_입력_오류다` | `status=NONE`, 51자 `q`, `maxAvailable=-1` → 400 `INVALID_INPUT` |
| `관리자만_볼_수_있다` | 고객 403, 로그인하지 않으면 401 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*ProductStockTest'` → FAIL (404)
- [x] **Step 3: 구현한다.** 옵션 ID가 없으면 `Inventory`를 부르지 않고 빈 페이지를 돌려준다. 상품명, 상태, 첫 사진은 그 페이지의 옵션만 한 번에 가져온다.
- [x] **Step 4:** `./gradlew build` → 성공
- [x] **Step 5:** 스토어를 다시 실행하고 `npm run api:generate`
- [x] **Step 6: 커밋** `feat(catalog): 모든 상품의 재고 목록 추가`

### Task 2: 관리자 목록에 필요한 정보 추가

**Files:**
- Modify: `catalog/application/ProductAdminService.java`, `catalog/web/ProductAdminController.java`, `order/web/OrderAdminController.java`
- Test: `catalog/ProductAdminTest.java`, `order/OrderQueryTest.java`

**Interfaces:**
- `ProductSummaryResponse`에 `@Nullable String imageUrl`, `AdminCategoryResponse category`, `int available`을 더한다. `available`은 모든 사이즈의 판매 가능 수량 합계다.
- `AdminOrderSummaryResponse`에 `String recipient`를 더한다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `ProductAdminTest.관리자_목록에_사진과_카테고리와_재고가_보인다` | 실재고 10·선점 2와 실재고 5인 두 사이즈 → `available` 13. 첫 사진의 주소. 사진이 없으면 `null`. `category.name`과 `category.group` |
| `ProductAdminTest.상품이_늘어도_관리자_목록의_쿼리_수가_같다` | 상품 2개와 20개, 서로 다른 카테고리 |
| `OrderQueryTest.관리자는_모든_주문을_상태와_번호로_찾는다` 수정 | `recipient`가 배송지의 받는 사람과 같음 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*ProductAdminTest' --tests '*OrderQueryTest'` → FAIL
- [x] **Step 3: 구현한다.**
- [x] **Step 4:** `./gradlew build` → 성공. 스토어를 다시 실행하고 `npm run api:generate`
- [x] **Step 5: 커밋** `feat(admin): 관리자 목록에 사진과 재고, 받는 사람 추가`

### Task 3: 고객 화면의 틀 나누기

동작은 바꾸지 않는다. 파일을 옮긴 이력이 남도록 `git mv`로 옮긴다.

**Files:**
- Move: `src/app/`의 `page.tsx`, `error.tsx`, `products`, `cart`, `checkout`, `login`, `signup`, `account`, `orders` → `src/app/(store)/`
- Create: `src/app/(store)/{layout,not-found}.tsx`, `src/components/{store-frame,page-not-found,page-links}.tsx`
- Modify: `src/app/{layout,not-found}.tsx`, `src/features/catalog/pagination.tsx`, `src/features/order/order-list.tsx`

**Interfaces:**
- `app/layout.tsx`: `html`, `body`, 본문 바로가기, `Providers`만 둔다.
- `StoreFrame({ children })`: 지금 `app/layout.tsx`의 `SiteFrame`과 머리글, 바닥글
- `PageNotFound()`: 지금 `app/not-found.tsx`의 내용. `(store)/not-found.tsx`는 이것만, `app/not-found.tsx`는 `StoreFrame`으로 감싸서 쓴다.
- `PageLinks({ page, pageCount, hrefOf }: { page: number; pageCount: number; hrefOf: (page: number) => string })`: `page`는 0부터 시작한다. 이전·다음 링크의 문구는 `commonMessages`로 옮긴다.

- [x] **Step 1:** `e2e/browse.spec.ts`의 `없는_상품은_404다`에 머리글의 검색창과 바닥글이 보이는지 확인을 더하고, `/no-such-page`도 확인 대상에 넣는다. 옮기기 전 화면에서 통과하는지 확인한다.
- [x] **Step 2: 옮기고 나눈다.**
- [x] **Step 3:** `npm run lint`, `typecheck`, `test`, `build`, `test:e2e` → 기존 테스트를 고치지 않고 모두 성공
- [x] **Step 4: 커밋** `refactor(web): 고객 화면의 틀을 폴더로 분리`

### Task 4: 관리자 틀, 권한, Dashboard

**Files:**
- Create: `src/app/admin/{layout,page,error}.tsx`, `src/features/admin/{admin-frame,require-admin,list,dashboard}.tsx`, `src/features/admin/{messages,admin-search,orders,stock,payment-reviews}.ts`, `src/features/member/home-path.ts`
- Modify: `src/features/member/{login-form,use-leave-when-logged-in,member-menu}`, `src/app/(store)/login/page.tsx`, `playwright.config.ts`, `e2e/support.ts`
- Test: Create `src/features/admin/admin-search.test.ts`, `src/features/member/home-path.test.ts`, `e2e/admin/access.spec.ts`

**Interfaces:**
- `homePathOf(member: Member, next: string | null): string`. `next`가 있으면 그 경로, 없으면 관리자는 `/admin`, 고객은 `/`
- `RequireAdmin({ children })`: `RequireLogin` 안에서 `member.role !== 'ADMIN'`이면 `You do not have access to this page.`와 `Back to Store` 링크
- `adminHref(path: string, params: Record<string, string | number | undefined>): string`. 빈 값과 `page=1`은 뺀다.
- `list.tsx`: `ListTools`(상태 선택과 검색. 폼이라 Enter로 검색하고, 바꾸면 첫 페이지로 감), `AdminTable`(가로로 움직이는 표), `EmptyList`
- `useOrderCount(status)`, `useLowStockCount()`, `useOpenReviewCount()`: `pageSize=1`로 조회한 `totalCount`
- API 호출의 `queryKey`는 `['admin', <업무>, ...]`로 시작한다. 처리한 뒤에는 `['admin']` 전체를 다시 불러온다.
- `e2e/support.ts`: `loginAsAdmin(page): Promise<void>`. `admin@notrevefc.local`로 로그인해 `/admin`에서 끝난다.
- Playwright의 프로젝트: `store`(`e2e/*.spec.ts`), `admin`(`e2e/admin/*.spec.ts`, `dependencies: ['store']`)

메뉴와 문구는 설계 3장과 4장의 이름을 그대로 쓴다. Dashboard의 설명은 차례로 `Paid and waiting to be started`, `Customise or dispatch next`, `Dispatch when finished`, `Failed refunds, unknown results and amount mismatches`, `5 or fewer available, on sale only`다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `homePathOf` | 관리자·`null` → `/admin`, 고객·`null` → `/`, 관리자·`/cart` → `/cart` |
| `adminHref` | `('/admin/orders', { status: 'PAID', page: 1 })` → `/admin/orders?status=PAID`. 모두 비면 `/admin/orders`. 이름에 `&`가 있어도 다시 읽으면 같음 |
| E2E `관리자로_로그인하면_할_일이_보인다` | `/login`에서 로그인 → `/admin`. 다섯 항목과 건수, 메뉴 8개. 고객의 머리글은 없음. `Orders to prepare` → `/admin/orders?status=PAID` |
| E2E `고객은_관리자_화면을_볼_수_없다` | 로그인하지 않으면 `/login?next=%2Fadmin`. 고객이면 안내만 보이고 메뉴는 없음. 고객 머리글에 `Admin` 링크가 없음 |
| E2E `관리자는_스토어와_관리_화면을_오간다` | `View Store` → 고객 홈의 `Admin` 링크 → `/admin` → `Sign Out` → 로그인 화면 |
| E2E `한_항목을_못_불러와도_나머지는_보인다` | 결제 확인의 응답만 500 → 그 항목만 오류, 나머지는 건수가 보임 |

- [x] **Step 2:** `npm test`, `npx playwright test --project=admin` → FAIL
- [x] **Step 3: 구현한다.** 없는 페이지 번호로 들어왔거나 처리한 뒤 그 페이지가 비면 `EmptyList`가 `Back to first page` 링크를 보여준다(Review Focus 5). 실제 확인은 Task 5의 목록에서 한다.
- [x] **Step 4:** `npm run lint`, `typecheck`, `test`, `build`, `test:e2e` → 성공
- [x] **Step 5:** 화면을 사용자에게 확인받는다.
- [x] **Step 6: 커밋** `feat(admin): 관리자 화면의 틀과 할 일 목록 추가`

### Task 5: 주문 처리

**Files:**
- Create: `src/app/admin/orders/page.tsx`, `src/app/admin/orders/[orderNumber]/page.tsx`, `src/features/admin/{order-list,order-detail,ship-dialog,cancel-order-dialog}.tsx`, `src/features/admin/{next-action.ts,form-dialog.tsx}`
- Modify: `src/features/admin/{orders,messages}.ts`
- Test: Create `src/features/admin/next-action.test.ts`, `e2e/admin/orders.spec.ts`

**Interfaces:**
- Consumes: Task 4의 `adminHref`, `list.tsx`, `loginAsAdmin`
- `nextActionOf(status: OrderStatus, customised: boolean): 'PREPARE' | 'START_MARKING' | 'SHIP' | 'DELIVER' | null`, `canCancel(status: OrderStatus): boolean`. 값은 설계 4장의 표를 따른다. 마킹이나 배지가 하나라도 있으면 `customised`다.
- `useAdminOrders(search)`, `useAdminOrder(orderNumber)`, `useOrderAction(orderNumber)`. 성공과 실패 모두 주문을 다시 불러온 뒤 끝난다.
- `FormDialog({ title, submitLabel, closeLabel, onSubmit, pending, error, children })`: 기존 `modal` 모양의 `<dialog>`. 처리하는 동안 두 버튼을 막고, 실패하면 입력을 남긴 채 오류를 보여준다. Task 6~9도 쓴다.
- 주소: `/admin/orders?status=&q=&orderId=&page=`. `q`는 주문번호, `orderId`는 결제 확인에서 오는 링크에만 쓴다. `orderId`로 걸렀을 때는 `Show all orders` 링크를 보여준다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `nextActionOf`, `canCancel` | 열 가지 상태 × 마킹 여부. 표에 없는 상태는 `null`, `false` |
| E2E `마킹한_주문을_배송_완료까지_처리한다` | 고객이 마킹한 셔츠를 주문 → 관리자가 주문번호로 찾음 → `Start Preparing` → `Start Customising` → `Mark as Dispatched`(Royal Mail, RM123456789GB) → `Mark as Delivered`. 단계마다 다음 버튼 하나만 보임. 고객의 주문 상세가 `Delivered` |
| E2E `마킹하지_않은_주문은_바로_발송한다` | `Preparing`에서 `Start Customising`이 없고 `Mark as Dispatched`가 있음. 송장번호가 비면 칸 아래에 `Tracking number must be up to 50 letters, numbers or hyphens.` |
| E2E `주문을_취소하고_재고를_되돌린다` | 재고 복구를 고르지 않으면 `Please choose whether to return the items to stock.` 고르고 사유를 쓰면 `Cancelled`, 이력에 사유. 고객의 주문 상세도 `Cancelled` |
| E2E `먼저_처리된_주문은_최신_상태를_보여준다` | 두 탭에서 같은 주문을 열고 한쪽에서 준비 시작 → 다른 쪽에서 누르면 `This action is not available for the current order status.`와 함께 `Preparing`과 그다음 버튼이 보임 |
| E2E `없는_페이지에서_첫_페이지로_간다` | `/admin/orders?page=999` → `Back to first page` → 주문이 보임 |
| E2E `주문_화면이_모바일에서_가로로_넘치지_않는다` | 목록, 상세, 취소 창 |

- [x] **Step 2:** `npm test`, `npx playwright test --project=admin --no-deps` → FAIL
- [x] **Step 3: 구현한다.** 발송 창에는 `The tracking number cannot be changed later.`, 취소 창에는 전액 환불 안내를 둔다. 마킹 제작 중이면 `Customised items are never returned to stock once customising has started.`를 더한다.
- [x] **Step 4:** Task 4의 Step 4와 같은 검사 → 성공
- [x] **Step 5:** 화면을 사용자에게 확인받는다.
- [x] **Step 6: 커밋** `feat(admin): 주문 처리 화면 추가`

### Task 6: 재고 관리

**Files:**
- Create: `src/app/admin/stock/page.tsx`, `src/features/admin/{stock-list,stock-change-dialog,stock-history-dialog,modal}.tsx`
- Modify: `src/features/admin/{stock,messages}.ts`, `src/features/admin/form-dialog.tsx`(창의 틀을 `modal.tsx`로 분리), `src/components/button.ts`(표 안의 작은 버튼), `src/lib/labels.ts`
- Test: Create `e2e/admin/stock.spec.ts`, `src/features/admin/stock.test.ts`

**Interfaces:**
- Consumes: Task 1의 API, Task 4의 `list.tsx`, Task 5의 `FormDialog`
- 주소: `/admin/stock?status=&q=&page=`. `status`가 없으면 `ON_SALE`, 모든 상태는 `status=ALL`
- `useStocks(search)`, `useReceiveStock(variantId)`, `useAdjustStock(variantId)`, `useStockChanges(variantId, page)`
- `productStatusLabel`: Draft, On Sale, Stopped. `stockChangeLabel`: Received, Adjusted, Reserved, Released, Sold, Returned

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| E2E 테스트 | 확인 |
|---|---|
| `적은_순으로_보고_입고한다` | 첫 줄은 판매 가능 0과 `Sold out`. 화면의 수량이 오름차순. `1986 Retro Home Shirt`의 S에 3개 입고 → 그 상품으로 검색하면 3과 `Low`. 끝나면 −3으로 조정해 되돌림 |
| `잘못된_조정을_알려준다` | 0 → `Adjustment cannot be zero.`, 빈 사유 → `Please enter a reason.`, 판매 가능 수량보다 많이 줄이면 `Stock cannot be reduced by more than the available quantity.` 입력은 남음 |
| `재고의_이력을_본다` | 입고한 뒤 이력의 첫 줄이 종류, 사유, `+3`과 맞음 |
| `상태로_거른다` | 처음에는 판매 중만. `Draft`를 고르면 Club Mug. 새로고침해도 유지 |
| `재고_화면이_모바일에서_가로로_넘치지_않는다` | 목록과 창 |

- [x] **Step 2:** 실행 → FAIL
- [x] **Step 3: 구현한다.** `Low`와 `Sold out`은 글자로도 표시한다. 재고 숫자를 바꾸는 테스트는 한 파일 안에서 차례로 실행한다.
- [x] **Step 4:** Task 4의 Step 4와 같은 검사 → 성공
- [x] **Step 5:** 화면을 사용자에게 확인받는다.
- [x] **Step 6: 커밋** `feat(admin): 재고 관리 화면 추가`

### Task 7: 상품 관리

**Files:**
- Create: `src/app/admin/products/{page.tsx,new/page.tsx,[id]/page.tsx}`, `src/features/admin/{product-list,product-form,product-detail,product-images,product-badges,product-sizes}.tsx`, `src/features/admin/{products,product-input,settings}.ts`
- Modify: `src/features/admin/messages.ts`, `src/components/field.tsx`(여러 줄 입력 `TextareaField`)
- Test: Create `src/features/admin/product-input.test.ts`, `e2e/admin/products.spec.ts`, `e2e/admin/files/{front,back}.png`

**Interfaces:**
- Consumes: Task 2의 목록 필드
- `settings.ts`의 `useCategories()`, `useBadges()`: 관리자 카테고리와 배지 전체. Task 9가 이 파일에 추가, 수정, 삭제를 더한다.
- `toPence(text: string): number`. 빈칸은 `null`이 아니라 호출하는 쪽에서 먼저 거르고, 잘못된 값은 `NaN`. 허용하는 형식은 `^\d+(\.\d{1,2})?$`이며 부동소수점 계산 없이 바꾼다.
- `fieldsFor(productType: ProductType): { kit: boolean; customisation: boolean }`. 설계 4장의 표를 따른다.
- `toProductRequest(form: FormData, productType: ProductType): { body: ProductRequest } | { errors: Record<string, string> }`. 숨긴 칸은 `null`로 보낸다. 잘못된 금액은 `Please enter an amount such as 19.99.`
- `uploadImages(productId: number, files: File[]): Promise<{ name: string; message: string }[]>`. 차례로 올리고 실패한 것만 돌려준다.
- 카테고리는 묶음별로 나눈 목록에서 `Kits > Shirts`처럼 보여준다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `toPence` | `80`→8000, `80.5`→8050, `19.99`→1999, `0.29`→29. `19.999`, `1,000`, `£20`, `-1`, `1e3` → `NaN` |
| `toProductRequest` | 일반 유형이면 입력이 남아 있어도 `season`, `kitType`, `markingPrice`가 `null`. 그 밖의 유니폼은 `markingPrice`만 `null`. 할인가가 비면 `clearance`는 `false`. 잘못된 금액 둘이면 오류도 둘 |
| E2E `상품을_등록해_판매하고_중지한다` | 유니폼 셔츠 등록 → `Draft` → 사진 없이 판매하면 `Products on sale must have at least one image.` → 사진 2장을 올리고 순서를 바꿈 → 재고 입고 → `Put on Sale` → 고객 상세에 보임 → `Stop Selling` → 고객 상세는 404 |
| E2E `카테고리에_따라_입력_칸이_바뀐다` | Kits > Shirts: 시즌, 종류, 마킹 금액. Kits > Socks: 시즌, 종류. Accessories > Headwear: 셋 다 없음. 셔츠에서 Headwear로 바꿔 저장하면 성공 |
| E2E `배지를_연결한_상품은_셔츠가_아닌_카테고리로_옮길_수_없다` | 저장하면 `Please unlink all badges before moving the product out of kit shirts.`가 보이고 입력이 남음. 배지를 해제하면 저장됨 |
| E2E `잘못된_사진만_실패한다` | 정상 PNG, 텍스트 파일, 정상 PNG → 사진 2장이 저장되고 텍스트 파일의 이름과 `Please upload a JPEG or PNG image no larger than 4000 x 4000 pixels.` |
| E2E `잘못된_금액을_칸_아래에_알려준다` | `19.999` → 요청을 보내지 않고 오류. 할인가가 정가보다 높으면 백엔드의 오류 |
| E2E `상품_화면이_모바일에서_가로로_넘치지_않는다` | 목록, 등록, 상세 |

- [x] **Step 2:** 실행 → FAIL
- [x] **Step 3: 구현한다.** 기본 정보, 배지, 사진, 판매 상태를 따로 저장한다. 사이즈 표의 링크는 `/admin/stock?status=ALL&q=<상품명>`이다. 만든 상품은 테스트가 끝날 때 판매를 중지한다.
- [x] **Step 4:** Task 4의 Step 4와 같은 검사 → 성공. 다시 실행해도 고객 테스트가 통과한다.
- [x] **Step 5:** 화면을 사용자에게 확인받는다.
- [x] **Step 6: 커밋** `feat(admin): 상품 관리 화면 추가`

### Task 8: 결제 확인

**Files:**
- Create: `src/app/admin/payment-reviews/page.tsx`, `src/features/admin/payment-review-list.tsx`
- Modify: `src/features/admin/{payment-reviews,messages}.ts`
- Test: Create `e2e/admin/payment-reviews.spec.ts`

**Interfaces:**
- Consumes: Task 4의 `adminHref`, `list.tsx`, Task 5의 `FormDialog`와 `orderId` 조건
- 주소: `/admin/payment-reviews?resolved=true&page=`
- `usePaymentReviews(search)`, `useRetryRefund(id)`, `useResolveReview(id)`
- 종류의 이름: `RESULT_UNKNOWN` Result unknown, `AMOUNT_MISMATCH` Amount mismatch, `REFUND_FAILED` Refund failed

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| E2E 테스트 | 확인 |
|---|---|
| `금액이_다른_결제를_확인하고_닫는다` | 고객이 `Amount mismatch` 카드로 결제 → 열린 항목에 요청 금액과 승인 금액 → 주문 링크를 누르면 그 주문 하나만 보임 → 메모 없이 닫으면 `Please enter a note.` → 메모를 쓰면 열린 목록에서 사라지고 닫힌 목록에 메모가 보임 |
| `실패한_환불만_다시_시도한다` | 흉내 낸 응답으로 `REFUND_FAILED`·환불 `FAILED`인 항목에만 `Retry Refund`. 누르면 `The refund will be retried shortly.` |
| `결제_확인이_모바일에서_가로로_넘치지_않는다` | 목록과 창 |

- [x] **Step 2:** 실행 → FAIL
- [x] **Step 3: 구현한다.** 재시도 버튼은 `refundStatus === 'FAILED'`일 때만 보여준다.
- [x] **Step 4:** Task 4의 Step 4와 같은 검사 → 성공
- [x] **Step 5:** 화면을 사용자에게 확인받는다.
- [x] **Step 6: 커밋** `feat(admin): 결제 확인 화면 추가`

### Task 9: 카테고리, 배지, 선수 관리

**Files:**
- Create: `src/app/admin/{categories,badges,players}/page.tsx`, `src/features/admin/{category-list,badge-list,player-list,delete-dialog}.tsx`
- Modify: `src/features/admin/{settings,messages}.ts`, `src/lib/labels.ts`
- Test: Create `e2e/admin/settings.spec.ts`

**Interfaces:**
- Consumes: Task 5의 `FormDialog`, Task 7의 `toPence`, `useCategories`, `useBadges`
- `DeleteDialog({ name, onDelete, pending, error })`: `Delete <이름>?`과 `This cannot be undone.`
- `useSaveCategory(id?)`, `useMoveCategory()`, `useDeleteCategory()`. 배지와 선수도 같은 형식이고, 선수는 `usePlayers()`도 만든다.
- `productTypeLabel`: `KIT_SHIRT` Kit shirt, `KIT_OTHER` Other kit, `GENERAL` General

- [ ] **Step 1: 실패하는 테스트를 작성한다.** 만드는 이름에는 무작위 값을 넣고, 끝나면 지운다.

| E2E 테스트 | 확인 |
|---|---|
| `카테고리를_추가하고_옮기고_지운다` | Accessories에 추가 → 맨 뒤 → 위로 한 칸 → 새로고침해도 유지 → 이름과 묶음 변경 → 새 묶음의 맨 뒤 → 삭제 확인 창 → 사라짐. 수정 창에는 상품 유형이 없음 |
| `지울_수_없으면_이유를_알려준다` | Kits > Shirts 삭제 → `Categories with products cannot be deleted.` 연결된 배지 → `Badges linked to products cannot be deleted.` 둘 다 목록에 남음 |
| `배지와_선수를_관리한다` | 추가, 수정, 삭제. 배지 금액은 파운드로 입력. 이미 쓰는 번호 → `This number is already taken.` |
| `이름이_겹치면_알려준다` | Kits에 `Shirts` 추가 → `This group already has a category with this name.` 입력은 남음 |
| `설정_화면이_모바일에서_가로로_넘치지_않는다` | 세 화면 |

- [ ] **Step 2:** 실행 → FAIL
- [ ] **Step 3: 구현한다.** 순서 버튼은 처음과 끝에서 막고, 옮기는 동안 그 묶음의 버튼을 모두 막는다. 버튼 이름은 `Move <이름> up`과 `Move <이름> down`이다.
- [ ] **Step 4:** Task 4의 Step 4와 같은 검사 → 성공
- [ ] **Step 5:** 화면을 사용자에게 확인받는다.
- [ ] **Step 6: 커밋** `feat(admin): 카테고리, 배지, 선수 관리 화면 추가`

### 마무리

- [ ] `./gradlew build`, 화면의 전체 검사, `npm run api:generate` 뒤 생성 파일에 변경이 없는지 확인한다.
- [ ] CI의 E2E 시간 제한 20분 안에 끝나는지 로컬 시간으로 가늠하고, 넘을 것 같으면 사용자에게 알린다.
- [ ] 브랜치 전체를 리뷰받고, 지적 사항을 확인해 반영한다.
- [ ] `docs/progress.md`에서 1-5 ②를 완료로 바꾸고 다음 할 일을 1-5 ③으로 바꾼다. 이 계획의 상태와 설계 문서에서 달라진 내용도 고친다.
- [ ] 병합 커밋 `merge: 관리자 화면`을 승인받아 `develop`에 `--no-ff`로 병합하고 브랜치를 삭제한다.
