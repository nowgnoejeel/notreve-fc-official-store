# 1-3 장바구니, 주문, 재고 선점 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 승인됨, 구현 완료 (2026-12-30). 실행 방식은 직접 구현(`superpowers:executing-plans`)

**Goal:** 회원이 마킹과 배지를 골라 장바구니에 담고, 배송비가 포함된 금액을 확인해 주문하면 재고를 10분간 선점한다. 취소하거나 만료되면 선점을 푼다.

**Architecture:** `cart`와 `order` 모듈을 추가한다. 의존 방향은 `order → cart → catalog → inventory`이고 `order`는 `catalog`, `inventory`, `member`도 직접 호출한다. 주문 생성은 한 트랜잭션에서 처리하며, 모든 주문 작업이 장바구니 → 주문 → 재고(옵션 ID 순) 순서로 행을 잠근다.

**Tech Stack:** 1-2와 같다. 새 라이브러리는 없다. 만료 작업은 Spring `@Scheduled`를 쓴다.

**Spec:** `docs/superpowers/specs/2026-12-30-store-roadmap-and-phase1-design.md`

## 결정

### 사용자가 정한 것

| 항목 | 내용 |
|---|---|
| 장바구니 | 회원 전용 |
| 배송비 | 전 세계 배송. 영국 £4.95, 유럽 £10, 그 밖의 나라 £15. 주문마다 한 번 |
| 결제 대기 중 다시 주문 | 이전 주문을 자동 취소하고 새로 선점 |
| 가격 변경 | 화면에서 본 총액을 함께 받고, 다르면 거절하고 새 금액을 알려준다 |
| 주문 범위 | 장바구니 전체 |
| 마킹 동의 | 마킹이나 배지가 있으면 취소 불가에 동의해야 주문 가능. 결제 전에는 취소 가능 |
| 만료 | 1분마다 확인해 10분이 지난 결제 대기 주문을 만료 |
| 재고 부족 | 하나라도 부족하면 전체를 거절하고 부족한 품목을 알려준다 |
| 관리자 | 주문 목록과 상세 조회만. 상태 변경은 1-4 |

### 이 계획에서 승인받은 결정

| 항목 | 내용 | 이유 |
|---|---|---|
| 유럽 국가 | 48곳. `AD AL AT AX BA BE BG CH CY CZ DE DK EE ES FI FO FR GG GI GR HR HU IE IM IS IT JE LI LT LU LV MC MD ME MK MT NL NO PL PT RO RS SE SI SK SM UA VA` | EU와 주변국. 영국령 채널 제도와 맨섬도 유럽 요금이다. 러시아, 벨라루스, 튀르키예는 그 밖의 나라로 둔다 |
| 장바구니 한도 | 항목 20개, 항목당 수량 1~10 | 한 회원이 재고를 많이 묶지 못하게 한다 |
| 같은 항목 | 사이즈, 마킹(선수 또는 직접 입력한 이름·번호), 배지가 모두 같으면 수량을 더한다. 10개를 넘으면 거절 | |
| 품절 표시 | 장바구니에는 품절을 표시하지 않고 주문 확인 화면에서 보여준다. 품절 상품도 담을 수는 있다 | 내 결제 대기 주문이 선점한 재고를 품절로 잘못 보여주지 않으려면 주문 정보가 필요한데, 장바구니가 주문을 참조하면 순환 의존이 된다 |
| 선수 정보 변경 | 담은 뒤 선수가 삭제되거나 이름·번호가 바뀌면 주문할 수 없고 다시 골라야 한다 | 고객이 본 것과 다른 이름을 되돌릴 수 없게 인쇄하는 일을 막는다 |
| 주문 확인 | `GET /api/checkout`으로 배송비, 총액, 품절을 미리 보여준다 | 고객이 본 총액을 주문 요청에 넣으려면 필요하다 |
| 주문 번호 | `261230-7K3M9QXA`처럼 UTC 날짜와 무작위 8자. API 경로에도 쓴다 | ID를 쓰면 전체 주문 수가 드러난다 |
| 중복 방지 키 | `Idempotency-Key` 헤더. 영문, 숫자, 하이픈 1~64자. 회원별로 구분하며, 내용이 달라도 같은 키면 기존 주문을 돌려준다 | |
| 새 주문 실패 | 품절 등으로 실패하면 이전 결제 대기 주문도 취소하지 않는다 | 한 트랜잭션이라 함께 되돌아간다 |
| 상태 이력 | 주문이 생기고 바뀔 때마다 이전 상태, 새 상태, 사유, 바꾼 회원(시스템이면 비움), 시각을 남긴다 | |
| 주문 상태 | 이번에는 `PENDING_PAYMENT`, `CANCELLED`, `EXPIRED`만 만든다 | 나머지는 쓰는 곳이 생기는 1-4에서 더한다 |
| 가격·판매 상태 | 상품 행을 잠그지 않는다. 주문과 동시에 바뀌면 바뀌기 직전 값으로 주문될 수 있다 | 인기 상품의 주문이 상품 행에서 줄 서지 않게 한다 |

## Global Constraints

- 1-1, 1-2 계획의 Global Constraints를 그대로 따른다.
- 모듈 간 외래 키는 만들지 않는다. 다른 모듈의 최상위 패키지 타입만 쓴다.
- 금액은 펜스 단위 정수다. 고객에게 정확한 재고 수량을 알려주지 않는다.
- 잠금 순서는 장바구니 → 주문 → 재고다. 재고는 관련된 옵션을 모두 모아 ID 순서로 한 번에 잠근다.
- 행을 잠그기 전에 그 엔티티를 조회하지 않는다. 이미 읽은 엔티티는 잠가도 옛 값일 수 있다.
- 결제 대기 주문을 찾을 때는 ID만 잠금 없이 조회한 뒤 기본 키로 잠그고 상태를 다시 확인한다. 보조 인덱스를 `for update`로 읽으면 갭 잠금 때문에 다른 회원의 주문과 교착될 수 있다.
- 명령은 `apps/internal/service`에서 실행한다. 테스트 명령은 `./gradlew :apps:api:test --tests '<이름>'`이다.

## Review Focus

1. 결제 대기 주문이 마지막 재고를 선점한 상태에서 같은 회원이 다시 주문: 품절이 아니라 새 주문으로 성공 (Task 4)
2. 같은 사이즈를 마킹만 다르게 두 항목 담음: 수량을 합쳐 재고를 확인 (Task 4)
3. 만료, 고객 취소, 새 주문이 동시에 같은 주문을 처리: 선점은 한 번만 풀림 (Task 5)
4. 주문한 뒤 상품명, 가격, 배송지를 수정하거나 삭제: 주문 내용은 그대로 (Task 4)
5. 중복 방지 키가 없거나 형식이 잘못됨: 500이 아닌 400 (Task 4)

## 파일 구조

`com/notrevefc/store/` 아래에 둔다. `*`는 이번에 바꾸는 기존 파일이다.

```
common/      BusinessException*, ApiExceptionHandler*
member/      AddressDetails*(domain에서 이동), AddressBook               다른 모듈에 공개
catalog/     Catalog, MarkingChoice, ItemSelection, Marking, ItemQuote   다른 모듈에 공개
└─ application/  ItemQuoteService
inventory/   Inventory*, NotEnoughStockException                         다른 모듈에 공개
cart/        Cart, CartLine                                              다른 모듈에 공개
├─ application/  CartService
├─ domain/       CartItem, CartItemRepository, CartErrorCode
└─ web/          CartController
order/
├─ application/  CheckoutService, OrderService, OrderReleaseService, OrderQueryService, OrderExpirationJob
├─ domain/       Order, OrderItem, OrderStatus, OrderStatusChange, OrderNumber, ShippingRegion, OrderErrorCode, 리포지토리
└─ web/          CheckoutController, OrderController, OrderAdminController, IdempotencyKey, OrderResponse
```

---

### Task 1: 선수의 시즌 제거와 동시 변경의 교착

**브랜치:** `feature/player-number-swap`

**Files:**
- Create: `db/migration/V9__player_without_season.sql`, `db/migration/V10__player_roster.sql`
- Modify: `Player.java`, `PlayerRepository.java`, `PlayerService.java`, `ProductQueryService.java`, `CatalogErrorCode.java`, `LocalCatalogSeeder.java`, `PlayerAdminController.java`, `docs/backlog.md`
- Test: `PlayerAdminTest.java`, `ProductBrowseTest.java`, `LocalCatalogSeederTest.java`

**결정 (2026-12-30 변경 승인):**
- 선수에서 시즌을 없애고 지금 마킹할 수 있는 선수만 관리한다. 번호는 전체 명단에서 겹치지 않는다. 기존 데이터는 가장 최근 시즌의 선수만 남긴다.
- 명단 전체를 잠그는 행(`player_roster`)을 하나 두고, 선수 등록·수정·삭제가 모두 그 행을 먼저 잠근다. 처음 계획한 "선수 행을 모두 잠그기"는 등록을 막지 못해, 수정과 등록·삭제가 겹칠 때의 교착이 오히려 늘었다.
- API: `GET /api/admin/players`, `POST` `{name, number}`. 응답 항목은 `{id, name, number}`

- [x] **Step 1:** 번호 맞바꾸기를 반복해 교착을 재현한다. 30회로는 나타나지 않고 5,000회 반복에서 매번 나타났다.
- [x] **Step 2:** 선수 테스트에서 시즌을 빼고 실패를 확인한 뒤 시즌을 없앤다.
- [x] **Step 3: 실패하는 테스트를 작성한다.** `선수_변경은_차례로_처리한다`: 명단을 잠가 둔 동안 수정, 등록, 삭제가 모두 기다리고, 풀면 200, 201, 204로 끝난다. 드물게 생기는 교착을 반복으로 찾는 대신 잠금을 확인한다.
- [x] **Step 4:** 명단 잠금을 구현한다. `--tests '*PlayerAdminTest'` → PASS, `./gradlew build` → 성공. 백로그 항목을 지운다.
- [x] **Step 5: 커밋** `refactor(catalog): 선수의 시즌 구분 제거`, `fix(catalog): 선수 변경이 겹칠 때 생기는 교착 해결` 후 병합

### Task 1-1: 배지의 시즌 제거

**브랜치:** `feature/badge-without-season`

**결정 (2026-12-30 추가 승인):** 시즌이 바뀌어도 같은 배지를 쓰므로 배지에서 시즌을 없앤다. 이름은 전체에서 겹치지 않는다. 마이그레이션(`V11__badge_without_season.sql`)은 시즌 칸만 없앤다. 기존 데이터는 로컬 예시 데이터뿐이라 DB를 지우고 새로 만들었다.

- API: `GET /api/admin/badges`, `POST` `{name, price}`. 응답 항목은 `{id, name, price}`
- 오류: `BADGE_NOT_ALLOWED` 400(`KIT`가 아닌 상품에 연결), `BADGE_STILL_LINKED` 409(배지가 연결된 채로 `KIT`에서 뺌. `BADGE_SEASON_MISMATCH`를 대신함)

- [x] **Step 1:** 테스트에서 배지의 시즌을 빼고 실패를 확인한 뒤 구현한다. `./gradlew build` → 성공
- [x] **Step 2:** 예시 배지와 선수를 실제 이름으로 바꾸고, 로컬 DB를 새로 만들어 확인한다.
- [x] **Step 3: 커밋** `refactor(catalog): 배지의 시즌 구분 제거`, `chore(catalog): 예시 배지와 선수를 실제 이름으로 변경` 후 병합

### Task 1-2: 배지를 동시에 바꿀 때의 교착

**브랜치:** `feature/badge-lock`

**결정 (2026-12-30 추가 승인):** 배지에서도 이름을 맞바꾸거나 수정이 등록·삭제와 겹치면 교착이 생기는 것을 부하 테스트로 확인했다. 선수처럼 목록 전체를 잠그는 행(`badge_list`, `V12__badge_list.sql`)을 하나 두고, 등록·수정·삭제가 모두 그 행을 먼저 잠근다.

- [x] **Step 1:** 실패하는 테스트 `배지_변경은_차례로_처리한다`를 작성하고 구현한다. `./gradlew build` → 성공
- [x] **Step 2: 커밋** `fix(catalog): 배지 변경이 겹칠 때 생기는 교착 해결` 후 병합

### Task 2: 장바구니와 마킹 선택

**브랜치:** `feature/cart`

**Files:**
- Create: `db/migration/V13__cart.sql`, 파일 구조의 `catalog` 공개 타입과 `ItemQuoteService`, `cart/*`
- Modify: `CatalogErrorCode.java`, `Product.java`, `ProductVariant.java`, `ProductRepository.java`, `docs/backlog.md`
- Test: `cart/CartTest.java`. `catalog/CatalogTables`를 테스트 최상위 패키지의 공개 클래스 `StoreTables`로 옮기고 장바구니 테이블을 더한다. 판매 중인 상품을 만드는 도우미 `TestCatalog`를 추가한다.

**Interfaces:**
- Produces (`catalog`):
  - `record MarkingChoice(Long playerId, String name, Integer number)`: 고객의 입력. 선수 ID만 있거나, 이름과 번호가 모두 있어야 한다(`PlayerOrCustomMarking`으로 검사).
  - `record Marking(Long playerId, String name, int number)`: 담을 때의 이름과 번호. 직접 입력이면 `playerId`가 `null`
  - `record ItemSelection(long variantId, Marking marking, Long badgeId)`: `marking`과 `badgeId`는 없으면 `null`
  - `record ItemQuote(long productId, String productName, String imageUrl, String size, int price, Integer salePrice, int markingPrice, String badgeName, int badgePrice, boolean onSale)`, `int unitAmount()`: 판매가 + 마킹 + 배지. 없는 금액은 0
  - `class Catalog`: `ItemSelection select(long variantId, MarkingChoice marking, Long badgeId)`(규칙을 검사), `List<ItemQuote> quote(List<ItemSelection> selections)`(같은 순서로 반환)
- Produces (`cart`):
  - `record CartLine(long id, ItemSelection selection, int quantity)`
  - `class Cart`: `List<CartLine> lines(long memberId)`, `List<CartLine> lockLines(long memberId)`(장바구니를 잠근다. `Propagation.MANDATORY`). 둘 다 담은 순서
- API:
  - `GET /api/cart` → `{items: [{id, productId, productName, imageUrl, variantId, size, price, salePrice, marking: {playerId, name, number, price}, badge: {id, name, price}, quantity, amount, onSale}], itemsAmount}`. `marking`, `badge`는 없으면 `null`. 담은 뒤 배지가 삭제됐으면 `badge`의 `name`은 `null`, `price`는 0. `itemsAmount`는 `onSale`인 항목의 합
  - `POST /api/cart/items` `{variantId, quantity, marking: {playerId} 또는 {name, number}, badgeId}` → 201, 장바구니
  - `PUT /api/cart/items/{id}` `{quantity}` → 200, 장바구니
  - `DELETE /api/cart/items/{id}` → 204
- 오류: `VARIANT_NOT_FOUND` 404(판매 중이 아닌 상품 포함), `MARKING_NOT_AVAILABLE` 400, `BADGE_NOT_AVAILABLE` 400, `PLAYER_NOT_FOUND` 404, `CART_ITEM_NOT_FOUND` 404, `CART_ITEM_LIMIT_EXCEEDED` 409, `CART_QUANTITY_EXCEEDED` 409

**테이블**
- `cart`: 기본 키 `member_id`. 회원별로 잠그기 위한 행이다.
- `cart_item`: `id`, `member_id`(FK `cart`), `variant_id`, `player_id null`, `marking_name varchar(20) null`, `marking_number int null`, `badge_id null`, `quantity int`, `created_at`, 인덱스 `(member_id, id)`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `선수와_배지를_골라_담는다` | 할인가 4000 + 마킹 1500 + 배지 700, 수량 2 → 항목 `amount=12400`, `itemsAmount=12400` |
| `이름과_번호를_직접_입력해_담는다` | `O'NEIL`, 12자, 1, 99 가능. 소문자, 한글, 13자, 하이픈으로 시작, 0, 100 → 400 `INVALID_INPUT` |
| `마킹은_선수와_직접_입력_중_하나만_고른다` | 선수와 이름을 함께, 이름만, 번호만, 빈 객체 → 400 `INVALID_INPUT` |
| `배지만_붙일_수_있다` | `marking=null`, 배지 1개 → 201 |
| `붙일_수_없는_마킹과_배지는_거절한다` | 마킹 불가 상품 → `MARKING_NOT_AVAILABLE`, 없는 선수 → `PLAYER_NOT_FOUND`, 연결되지 않은 배지 → `BADGE_NOT_AVAILABLE` |
| `판매_중이_아닌_상품은_담을_수_없다` | 준비 중, 판매 중지, 없는 ID → 404 `VARIANT_NOT_FOUND` |
| `같은_항목은_수량을_더하고_다르면_나눈다` | 같은 구성 2번 → 1항목. 마킹, 번호, 배지 중 하나라도 다르면 별도 항목 |
| `한도를_넘으면_거절한다` | 6 + 5 → 409 `CART_QUANTITY_EXCEEDED`이고 수량은 6. 21번째 항목 → 409 `CART_ITEM_LIMIT_EXCEEDED`. 수량 0, 11 → 400 |
| `동시에_담아도_한_항목에_수량이_맞는다` | 첫 장바구니에 같은 항목 1개씩 동시 5건 → 1항목, 수량 5 |
| `장바구니를_잠그면_변경이_기다린다` | `Cart.lockLines`로 잠근 동안 담기가 기다리고, 풀면 201 |
| `수량을_바꾸고_지운다` | 200, 204, 이후 404 `CART_ITEM_NOT_FOUND` |
| `다른_회원의_항목은_바꿀_수_없다` | 수정과 삭제 404, 항목은 그대로 |
| `담은_뒤_살_수_없게_된_항목을_알려준다` | 판매 중지, 마킹 중단, 선수 삭제, 선수 번호 변경, 배지 연결 해제 → `onSale=false`, 합계에서 제외 |
| `가격이_바뀌면_현재_가격으로_보여준다` | 담은 뒤 정가 수정 → 새 금액 |
| `항목이_늘어도_쿼리_수가_같다` | 항목 2개와 10개의 조회 문장 수가 같음 |
| `로그인해야_쓸_수_있다` | 401 `LOGIN_REQUIRED` |

- [x] **Step 2:** `--tests '*CartTest'` → FAIL
- [x] **Step 3: 구현한다.** 직접 입력 이름은 `[A-Z][A-Z '-]{0,11}`이다. 장바구니를 바꿀 때는 `cart` 행을 잠근 뒤 항목을 조회한다(잠그는 방법은 Task 7에서 바꿈). 같은 항목인지는 잠근 상태에서 `ItemSelection`을 비교한다.
- [x] **Step 4:** 같은 명령 → PASS, `--tests '*ModularityTest'` → PASS, `./gradlew build` → 성공. 백로그의 마킹 검사 항목을 지운다.
- [x] **Step 5: 커밋** `feat(cart): 장바구니와 마킹 선택 추가` 후 병합

### Task 3: 재고 선점과 해제

**브랜치:** `feature/inventory-reservation`

**Files:**
- Create: `db/migration/V14__stock_reservation.sql`, `inventory/NotEnoughStockException.java`
- Modify: `Inventory.java`, `StockService.java`, `Stock.java`, `StockChange.java`, `StockChangeType.java`, `StockRepository.java`, `StockAdminController.java`
- Test: `inventory/StockReservationTest.java`. `Concurrently`에 HTTP 요청이 아닌 작업을 동시에 실행하는 `call`을 더한다.

**Interfaces:**
- Produces (`Inventory`, 모두 `Propagation.MANDATORY`. `quantities`는 옵션 ID별 수량):
  - `void lock(Collection<Long> variantIds)`: ID 순서로 한 번에 잠근다.
  - `void reserve(long orderId, Map<Long, Integer> quantities)`: 부족한 옵션이 있으면 아무것도 바꾸지 않고 예외
  - `void release(long orderId, Map<Long, Integer> quantities, String reason)`
  - `class NotEnoughStockException extends BusinessException`: 코드 `STOCK_NOT_ENOUGH`, `Set<Long> variantIds()`는 부족한 옵션 전부
- 관리자 이력 응답에 `reservedAfter`, `orderId`를 더한다.

**테이블 `stock_change`:** `reserved_after int not null`(기존 행은 0), `order_id bigint null`을 추가한다. 종류에 `RESERVATION`(수량 양수), `RELEASE`(음수)를 더한다. 이때 수량은 선점 수량의 증감이고 실재고는 그대로다. 선점의 사유는 `주문 선점`이다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `선점하고_풀면_이력이_남는다` | 실재고 5에서 3 선점 → `reserved=3, available=2`, 해제 → `reserved=0`. 이력에 종류, ±3, `reservedAfter`, 주문 ID, 사유 |
| `하나라도_부족하면_아무것도_선점하지_않는다` | 옵션 3개 중 2개 부족 → 예외의 `variantIds`가 그 2개, 모든 재고와 이력은 그대로 |
| `동시에_선점해도_재고를_넘지_않는다` | 재고 5, 1개씩 동시 20건 → 5건 성공, `reserved=5` |
| `순서가_반대인_선점도_교착되지_않는다` | {A, B}와 {B, A} 동시 20건 → 모두 성공 |
| `선점한_것보다_많이_풀_수_없다` | `IllegalStateException`, 재고는 그대로 |
| `트랜잭션_없이_선점할_수_없다` | `IllegalTransactionStateException` |

- [x] **Step 2:** `--tests '*StockReservationTest'` → FAIL
- [x] **Step 3: 구현한다.** 수량 규칙은 `Stock.reserve(int)`, `Stock.release(int)`에 둔다.
- [x] **Step 4:** `--tests '*Stock*Test'` → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(inventory): 재고 선점과 해제 추가` 후 병합

### Task 4: 주문 확인과 주문 생성

**브랜치:** `feature/order-create`

**Files:**
- Create: `db/migration/V15__orders.sql`, `member/AddressBook.java`, `order/`의 `CheckoutService`, `OrderService`, `domain/*`, `CheckoutController`, `OrderController`, `IdempotencyKey`, `OrderResponse`
- Modify: `AddressDetails.java`(이동), `AddressService.java`, `BusinessException.java`, `ApiExceptionHandler.java`, `Concurrently.java`(요청마다 번호를 받는 형태 추가), `StoreTables.java`
- Test: `order/ShippingRegionTest.java`(단위), `order/OrderCreateTest.java`

**Interfaces:**
- Consumes: `Cart.lines`, `Cart.lockLines`, `Catalog.quote`, `Inventory.lock/reserve/release/levels`
- Produces:
  - `AddressBook.get(long memberId, long addressId)` → `AddressDetails`. 없으면 `ADDRESS_NOT_FOUND`
  - `new BusinessException(ErrorCode, Map<String, Object> properties)`: 오류 응답 본문에 항목을 더한다.
  - `enum ShippingRegion { UK, EUROPE, WORLD }`: `static of(String countryCode)`, `int fee()` 495, 1000, 1500
  - `Order OrderService.create(long memberId, String idempotencyKey, NewOrder order)`, `record NewOrder(long addressId, int expectedTotal, boolean customisationAgreed)`. 새로 만들었는지도 함께 반환한다.
  - `Order.changeStatus(OrderStatus next, String reason, Long memberId)`: 허용된 전이만 바꾸고 이력을 남긴다. `Map<Long, Integer> Order.quantities()`: 옵션별 합계
- API:
  - `GET /api/checkout?addressId=` → `{items: [{cartItemId, productName, size, marking, badge, quantity, amount, status}], itemsAmount, shippingFee, totalAmount, customised, orderable}`. `status`는 `ORDERABLE`, `OUT_OF_STOCK`, `NOT_ON_SALE`. `NOT_ON_SALE`은 합계에서 뺀다. 내 결제 대기 주문이 선점한 수량은 살 수 있는 것으로 본다. 모든 항목이 `ORDERABLE`일 때만 `orderable=true`
  - `POST /api/orders`, 헤더 `Idempotency-Key`, `{addressId, expectedTotal, customisationAgreed}` → 201, 주문 상세. 같은 키의 재요청은 200, 기존 주문
  - 주문 상세: `{orderNumber, status, items: [{productId, productName, size, unitPrice, marking: {name, number, price}, badge: {name, price}, quantity, amount}], itemsAmount, shippingFee, totalAmount, address, expiresAt, createdAt}`. `unitPrice`는 마킹과 배지를 뺀 판매가
- 오류: `CART_EMPTY` 409, `CART_ITEM_NOT_ON_SALE` 409(`cartItemIds`), `OUT_OF_STOCK` 409(`cartItemIds`), `ORDER_AMOUNT_CHANGED` 409(`totalAmount`), `CUSTOMISATION_AGREEMENT_REQUIRED` 400

- 구현하며 정한 것: 장바구니가 비면 주문 확인도 409 `CART_EMPTY`다. 중복 방지 키는 대소문자를 구분한다. 필요한 헤더나 파라미터가 빠지면 모든 API가 400 `INVALID_INPUT`으로 응답한다.

**테이블**
- `orders`: `id`, `order_number varchar(20)` 고유, `member_id`, `idempotency_key varchar(64)`, `status varchar(20)`, `items_amount`, `shipping_fee`, `total_amount`, 배송지 칸(`member_address`와 같은 이름과 길이), `customisation_agreed_at null`, `expires_at`, `created_at`. 고유 `(member_id, idempotency_key)`, 인덱스 `(member_id, id)`, `(status, expires_at)`
- `order_item`: `id`, `order_id`, `product_id`, `variant_id`, `product_name varchar(100)`, `size varchar(20)`, `unit_price`, `marking_name`, `marking_number`, `marking_price`, `badge_name varchar(50)`, `badge_price`, `quantity`, `amount`
- `order_status_change`: `id`, `order_id`, `from_status null`, `to_status`, `reason varchar(200) null`, `member_id null`, `created_at`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `나라로_배송비를_정한다` | `GB` 495, `FR`·`JE` 1000, `KR`·`US`·`RU` 1500. 유럽 48곳은 모두 ISO 코드 |
| `주문_확인에서_배송비와_총액을_보여준다` | 상품 12000을 영국, 프랑스, 한국으로 → 12495, 13000, 13500 |
| `주문하면_재고를_선점하고_10분_뒤를_만료_시각으로_정한다` | 201, `PENDING_PAYMENT`, `expiresAt - createdAt` = 10분, `reserved` 증가, 장바구니는 그대로, 상태 이력 1건 |
| `주문_내용은_나중에_바뀌지_않는다` | 주문 뒤 상품명·가격 수정, 선수 삭제, 배지 이름 수정, 배송지 삭제 → DB의 주문과 항목이 그대로 |
| `같은_키로_다시_요청하면_기존_주문을_돌려준다` | 201 다음 200, 같은 `orderNumber`. 동시 10건 → 주문 1건, 선점 1번. 다른 회원의 같은 키는 별도 주문 |
| `중복_방지_키가_없거나_잘못되면_입력_오류다` | 없음, 빈 값, 65자, 한글 → 400 `INVALID_INPUT` |
| `재고_1개에_동시_100명이_주문하면_1건만_성공한다` | 201 1건, 409 `OUT_OF_STOCK` 99건, `reserved=1`, 주문 1건 |
| `부족한_항목을_모두_알려준다` | 3항목 중 2항목 부족 → 그 `cartItemIds`, 선점 없음 |
| `같은_사이즈는_합쳐서_재고를_확인한다` | 재고 3, 마킹이 다른 두 항목이 2개씩 → 409, 두 항목 모두 `cartItemIds`에 있음 |
| `본_금액과_다르면_주문하지_않는다` | 가격 변경 뒤 옛 총액 → 409 `ORDER_AMOUNT_CHANGED`, `totalAmount`는 새 금액, 주문 없음 |
| `마킹이나_배지가_있으면_동의해야_한다` | 마킹만, 배지만 각각 미동의 400, 동의 201과 `customisation_agreed_at` 저장. 무지 상품은 동의 없이 201 |
| `살_수_없는_항목이_있으면_주문하지_않는다` | 판매 중지 → 409 `CART_ITEM_NOT_ON_SALE` |
| `빈_장바구니와_다른_회원의_배송지는_거절한다` | 409 `CART_EMPTY`, 404 `ADDRESS_NOT_FOUND` |
| `다시_주문하면_이전_결제_대기_주문을_취소한다` | 재고 1을 내가 선점한 상태 → 확인 화면 `orderable=true`, 새 주문 201, 이전 주문 `CANCELLED`(사유 `새 주문으로 대체`), `reserved=1` |
| `새_주문이_실패하면_이전_주문은_남는다` | 품절로 409 → 이전 주문 `PENDING_PAYMENT`, 선점 그대로 |
| `여러_회원이_동시에_다시_주문해도_교착되지_않는다` | A와 B를 엇갈려 선점한 회원 20명이 동시에 반대 상품으로 다시 주문 → 모두 201, 선점 합계가 맞음 |

- [x] **Step 2:** `--tests 'com.notrevefc.store.order.*'` → FAIL
- [x] **Step 3: 구현한다.** 주문 생성 순서는 다음과 같다.
  1. 장바구니를 잠근다. 같은 회원의 주문은 여기서 차례로 처리된다.
  2. 같은 키의 주문이 있으면 반환한다. DB의 고유 제약은 마지막 안전장치다.
  3. 빈 장바구니, 배송지, 판매 가능 여부, 동의, 총액 순서로 확인한다.
  4. 이전 결제 대기 주문을 기본 키로 잠그고 상태를 다시 확인한다.
  5. 새 주문을 저장하고, 이전 주문과 새 주문의 옵션을 모아 `Inventory.lock`으로 잠근다.
  6. 이전 주문을 취소해 선점을 풀고 새 주문을 선점한다. `NotEnoughStockException`은 `OUT_OF_STOCK`으로 바꾼다.

  주문 번호의 무작위 8자는 `SecureRandom`과 헷갈리는 글자를 뺀 `23456789ABCDEFGHJKLMNPQRSTUVWXYZ`를 쓴다. `IdempotencyKey`는 `String` 생성자에서 형식을 검사하는 record다. 헤더 누락도 `ApiExceptionHandler`에서 `INVALID_INPUT`으로 바꾼다. 동시 주문 테스트는 실제 로그인 대신 `spring-security-test`의 `authentication(...)`을 쓴다.
- [x] **Step 4:** 같은 명령 → PASS, `--tests '*ModularityTest'` → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(order): 주문 생성과 재고 선점 추가` 후 병합

### Task 5: 주문 취소와 만료

**브랜치:** `feature/order-release`

**Files:**
- Create: `order/application/{OrderReleaseService,OrderExpirationJob}.java`
- Modify: `OrderController.java`, `OrderRepository.java`, `StoreApplication.java`(`@EnableScheduling`), `application.yaml`, `IntegrationTest.java`
- Test: `order/OrderReleaseTest.java`

**Interfaces:**
- Produces:
  - `Order OrderReleaseService.cancel(long memberId, String orderNumber)`
  - `boolean OrderReleaseService.expire(long orderId, Instant now)`: 이미 처리됐거나 시간이 남았으면 `false`
  - `void OrderExpirationJob.run()`
- API: `POST /api/orders/{orderNumber}/cancel` → 200, 주문 상세
- 설정: `store.orders.expiration-cron`. 기본 `0 * * * * *`, 테스트는 `-`(실행 안 함)
- 오류: `ORDER_NOT_FOUND` 404(다른 회원의 주문 포함), `ORDER_NOT_CANCELLABLE` 409

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `결제_전에는_취소할_수_있다` | 마킹 주문도 200 `CANCELLED`, `reserved=0`, 이력의 사유 `고객 취소`와 회원 ID |
| `끝난_주문은_취소할_수_없다` | 취소됨, 만료됨 → 409 `ORDER_NOT_CANCELLABLE`, 재고는 그대로 |
| `다른_회원의_주문은_취소할_수_없다` | 404, 주문은 그대로 |
| `시간이_지난_주문만_만료시킨다` | 지난 주문 2건, 남은 주문 1건 → 2건만 `EXPIRED`, 선점 해제, 사유 `결제 시간 초과`, 바꾼 회원은 비어 있음 |
| `한_건이_실패해도_나머지를_만료시킨다` | 재고 행의 선점 수량을 0으로 망가뜨린 주문 1건 + 정상 1건 → 정상 주문은 `EXPIRED` |
| `취소와_만료와_새_주문이_겹쳐도_한_번만_푼다` | 만료 시각이 지난 같은 주문에 셋을 동시에 실행, 20회 반복 → 서버 오류 없음, `reserved`는 새 주문의 수량과 같음 |
| `만료_작업을_동시에_실행해도_한_번만_푼다` | 두 스레드 → 해제 이력 1건 |

- [x] **Step 2:** `--tests '*OrderReleaseTest'` → FAIL
- [x] **Step 3: 구현한다.** 만료 작업은 `(status, expires_at)` 인덱스로 오래된 주문 ID를 1,000건까지 찾고, 주문마다 별도 트랜잭션에서 처리한다. 실패는 로그를 남기고 다음 주문으로 넘어간다. 앱이 여러 대여도 행을 잠근 뒤 상태를 다시 확인하므로 안전하다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(order): 주문 취소와 만료 추가` 후 병합

### Task 6: 주문 내역과 관리자 조회

**브랜치:** `feature/order-query`

**Files:**
- Create: `order/application/OrderQueryService.java`, `order/domain/OrderItemSummary.java`, `order/domain/OrderSpecifications.java`, `order/web/OrderAdminController.java`, `order/web/OrderSummaryResponse.java`
- Modify: `OrderController.java`, `OrderRepository.java`, `Order.java`, `OrderStatusChange.java`
- Test: `order/OrderQueryTest.java`

**Interfaces:**
- API (모두 최신순):
  - `GET /api/orders?page=&pageSize=` → `{items: [{orderNumber, status, firstProductName, itemCount, totalAmount, expiresAt, createdAt}], page, pageSize, totalCount}`. `itemCount`는 항목 수
  - `GET /api/orders/{orderNumber}` → 주문 상세
  - `GET /api/admin/orders?status=&orderNumber=&page=&pageSize=` → 위 항목 + `memberId`. `orderNumber`는 전체 일치
  - `GET /api/admin/orders/{orderNumber}` → 주문 상세 + `memberId`, `customisationAgreedAt`, `statusChanges: [{from, to, reason, memberId, createdAt}]`(오래된 순)

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `내_주문만_최신순으로_보인다` | 다른 회원의 주문은 목록에 없고 상세는 404 `ORDER_NOT_FOUND` |
| `주문_상세를_보여준다` | 마킹, 배지, 배송지, 금액 |
| `관리자는_모든_주문을_상태와_번호로_찾는다` | 필터 없음, `status=EXPIRED`, 주문 번호. `status=NONE` → 400 |
| `관리자는_상태_이력을_본다` | 생성과 취소 2건의 내용 |
| `고객은_관리자_조회를_쓸_수_없다` | 403 `ACCESS_DENIED` |
| `주문이_늘어도_쿼리_수가_같다` | 주문 2건과 20건의 고객·관리자 목록 문장 수가 각각 같음 |

- [x] **Step 2:** `--tests '*OrderQueryTest'` → FAIL
- [x] **Step 3: 구현한다.** 목록의 첫 상품명과 항목 수는 조회한 주문 ID로 한 번에 가져온다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5:** 로컬에서 예시 고객으로 담기 → 주문 확인 → 주문 → 다시 주문 → 취소를 실행한다. 주문 하나를 그대로 두고 10분 뒤 1분 안에 만료되는지, 예시 관리자로 이력이 보이는지 확인한다.
- [x] **Step 6: 커밋** `feat(order): 주문 내역과 관리자 조회 추가` 후 병합하고 푸시. CI 성공 확인.

### Task 7: 첫 장바구니 요청이 겹칠 때의 교착

**브랜치:** `feature/cart-lock-deadlock`

**결정 (2026-12-30 추가 승인):** 1-3 코드 리뷰에서 찾았다. `cart` 행을 만들면서 잠그면, 행을 만든 요청이 롤백될 때 기다리던 요청끼리 교착된다. 담기 직전에 행을 따로 커밋하고, 그 뒤에는 모두 `select ... for update`로만 잠근다. 담기가 실패하면 빈 장바구니 행이 남지만 동작에는 영향이 없다. 가입할 때 행을 만드는 방법은 회원과 장바구니가 엮이고, 재시도는 원인이 남아 택하지 않았다.

같은 리뷰에서 나온 V11의 배지 이름 중복은 고치지 않는다. 기존 데이터가 로컬 예시뿐이고, 이미 적용한 마이그레이션을 고치면 체크섬 오류가 난다.

- [x] **Step 1:** `첫_요청이_실패해도_기다리던_담기는_성공한다`로 교착을 재현한다. `--tests '*CartTest'` → FAIL
- [x] **Step 2:** 구현한다. 새 테스트 20회 반복 → PASS, `./gradlew build` → 성공
- [x] **Step 3: 커밋** `fix(cart): 첫 장바구니 요청이 겹칠 때 생기는 교착 해결` 후 병합
