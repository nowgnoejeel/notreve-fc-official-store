# 1-2 카탈로그, 마킹, 재고 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 승인됨, 구현 완료 (2026-12-30). 실행 방식은 직접 구현(`superpowers:executing-plans`)

**Goal:** 관리자가 상품, 선수 명단, 배지, 이미지, 재고를 관리하고, 고객이 판매 중인 상품을 찾아 사이즈별 품절 여부와 마킹 선택지를 볼 수 있게 한다.

**Architecture:** `catalog`와 `inventory` 모듈을 추가한다. `catalog`가 `inventory`를 호출하고 반대 방향은 없다. `inventory`는 상품을 모르고 옵션 ID(`variantId`)만 안다. 재고 변경은 재고 행을 비관적 잠금으로 잠근 뒤 처리한다.

**Tech Stack:** 1-1과 같다. 새 라이브러리는 없다.

**Spec:** `docs/superpowers/specs/2026-12-30-store-roadmap-and-phase1-design.md`

## 결정

### 사용자가 고른 것

| 항목 | 내용 | 이유 |
|---|---|---|
| 재고 동시성 | 비관적 잠금(`SELECT FOR UPDATE`). 1-3의 선점도 같은 방식 | 규칙을 엔티티에 두고 부족한 품목을 한 번에 알려주기 쉽다 |
| 이미지 저장 | 서버 디스크에 파일, DB에는 파일 이름과 순서 | 추가 인프라가 없다. 앱 서버를 여러 대로 늘리면 공유 저장소로 옮긴다 |
| 가격 | 상품에 정가(`price`)와 할인가(`salePrice`)를 둔다 | 주요 커머스 플랫폼이 공통으로 쓰는 방식이다. 프로모션은 3단계에서 별도로 만든다 |
| 상품명 검색 | `LIKE` 부분 일치 | 구단 스토어의 상품 수에서는 충분하다. 4단계에서 측정한다 |

### 이 계획에서 승인받은 결정

| 항목 | 내용 |
|---|---|
| 분류 | enum `KIT`, `TRAINING`, `MEN`, `WOMEN`, `KIDS`, `RETRO`, `ACCESSORY`, `CLEARANCE`. 관리자가 추가하는 기능은 없다 |
| 사이즈 | enum `XS`, `S`, `M`, `L`, `XL`, `XXL`, `XXXL`, `XXXXL`, `XXXXXL`, `AGE_7_8`, `AGE_9_10`, `AGE_11_12`, `AGE_13_14`, `ONE_SIZE`. 오타를 막고 선언한 순서로 보여준다. 새 사이즈는 코드를 고쳐야 한다 |
| 가격 규칙 | 정가는 1~1,000,000펜스. 할인가는 선택이며 1펜스 이상, 정가 미만. 사이즈별로 다르지 않다. 할인 기간 예약은 없고 관리자가 직접 넣고 뺀다 |
| 유니폼 | `KIT` 분류에는 시즌(`2026-27`)과 종류(`HOME`, `AWAY`, `THIRD`, `GOALKEEPER`)가 필수고, 다른 상품에는 넣을 수 없다 |
| 이름·번호 마킹 | `KIT` 상품만 가능. `markingPrice`가 `null`이면 불가, 가능하면 1~10,000펜스 |
| 선수 | 이름, 번호. 번호는 겹치지 않는다. 처음에는 시즌별로 관리했으나 1-3 Task 1에서 시즌을 없앴다. 이름은 영문 대문자로 시작하고 영문 대문자·공백·하이픈·아포스트로피로 20자 이내 |
| 배지 | 이름, 추가 금액(1~10,000펜스). 이름은 겹치지 않는다. 처음에는 시즌별로 관리했으나 1-3을 진행하며 시즌을 없앴다. `KIT` 상품에 연결하며, 이름·번호 마킹이 안 되는 상품에도 연결할 수 있다 |
| 예시 배지 | `Reimerp League Player` £7, `RL Player And No Room For Racism` £12. 레퍼런스의 2026-27 홈 레플리카와 같은 금액이다 |
| 배지 연결 보호 | 상품에 연결된 배지는 삭제할 수 없다. 배지가 연결된 상품은 `KIT`에서 빼기 전에 연결을 풀어야 한다 |
| 고객의 마킹 선택 | 직접 입력 검사, 배지 선택, 금액 계산은 장바구니와 함께 1-3에서 만든다 |
| 상품 상태 | `DRAFT` → `ON_SALE` ↔ `STOPPED`. 준비 중으로는 돌아갈 수 없다. 판매하려면 이미지가 1장 이상 있어야 한다 |
| 삭제 | 상품과 사이즈는 삭제하지 않는다. 주문과 재고 이력이 참조하기 때문이다. 상품은 판매 중지, 사이즈는 재고 0으로 판매를 끝낸다 |
| 품절 | 목록에 계속 보이고 `soldOut`으로 표시한다. 고객에게 정확한 수량은 알려주지 않는다 |
| 재고 조정 | 최종 수량이 아닌 증감량으로 입력한다. 그사이 팔린 수량을 덮어쓰지 않는다 |
| 모듈 간 FK | 만들지 않는다. 옵션과 재고 행은 같은 트랜잭션에서 만들고 삭제하지 않는다 |
| 이미지 | JPEG, PNG. 5MB, 가로세로 각 4,000px, 상품당 8장까지. `/images/{파일 이름}`으로 공개 |
| 목록 | `page`는 0~100,000, `pageSize`는 1~60(기본 24). 정렬 `LATEST`(기본), `PRICE_ASC`, `PRICE_DESC`. 가격순은 할인가가 있으면 할인가로 비교한다 |
| 동시 수정 | 두 관리자가 같은 상품을 고치면 나중에 저장한 내용이 남는다 |

## Global Constraints

- 1-1 계획의 Global Constraints를 그대로 따른다. 모듈 경계, Flyway, UTC `Instant`, Testcontainers `mysql:9.7`, 한국어 메시지, 커밋 승인 규칙이 포함된다.
- 1~3단계에는 Redis와 캐시를 넣지 않는다.
- 금액은 펜스 단위 정수다. 응답의 금액 필드도 펜스다.
- 모든 업무 오류는 모듈별 `ErrorCode` enum과 `BusinessException`으로 응답한다. 입력값 검사 실패는 400 `INVALID_INPUT`이다.
- 에버튼의 로고, 이미지, 상품 사진을 쓰지 않는다(2027-01-01에 수정한 이미지는 쓰는 것으로 변경). 배지와 선수는 레퍼런스의 이름을 쓰되, Premier League는 Reimerp League로 바꿔 쓴다(1-5 ①을 진행하며 변경).
- 작업마다 `./gradlew build`가 통과한 뒤 커밋하고 `develop`에 병합한다. 명령은 `apps/internal/service`에서 실행한다.

## Review Focus

1. 재고 5개에서 1개씩 줄이는 조정 10건이 동시에 도착: 5건만 성공하고 재고는 0 (Task 1)
2. 확장자나 `Content-Type`만 이미지인 파일: 내용을 확인해 거절 (Task 5)
3. 검색어 `%`, `_`, `\`: 모든 상품이 아니라 그 글자가 든 상품만 검색 (Task 6)
4. 준비 중이거나 중지된 상품의 ID로 직접 조회: 존재 여부를 알리지 않고 404 (Task 6)
5. 가격이 같은 상품이 여러 페이지에 걸침: 중복이나 누락 없이 조회 (Task 6)

## 파일 구조

`apps/internal/service/apps/api/src/main/java/com/notrevefc/store/` 아래에 둔다.

```
inventory/
├─ Inventory.java, StockLevel.java                 다른 모듈에 공개
├─ application/  StockService
├─ domain/       Stock, StockChange, StockChangeType, InventoryErrorCode, 리포지토리
└─ web/          StockAdminController, NotZero
catalog/                                           공개 타입은 1-3에서 필요한 만큼 정한다
├─ application/  ProductAdminService, ProductImageService, PlayerService, BadgeService, ProductQueryService
├─ domain/       CatalogErrorCode, ProductSpecifications, Product, ProductDetails, ProductVariant, ProductImage, Player, Badge, enum, 리포지토리
├─ image/        ImageStorage, ImageProperties, ImageWebConfig
├─ web/          ProductAdminController, PlayerAdminController, BadgeAdminController, ProductController
└─ seed/         LocalCatalogSeeder
```

테스트는 같은 패키지 구조로 `src/test/java`에 둔다.

---

### Task 1: 재고 입고와 조정

**브랜치:** `feature/inventory`

**Files:**
- Create: `db/migration/V4__inventory.sql`, 위 구조의 `inventory/*`, `common/{PageQuery,PageResponse}.java`
- Modify: `common/ApiExceptionHandler.java`
- Test: `inventory/StockTest.java`

**Interfaces:**
- Consumes: `LoginMember`, `BusinessException`, `ErrorCode`
- Produces (`common`): 모든 목록 API가 쓰는 `record PageQuery(Integer page, Integer pageSize)`(`Pageable toPageable(Sort)`)와 `record PageResponse<T>`(`of(Page<E>, Function<E, T>)`)
- Produces (`inventory` 최상위 패키지):
  - `record StockLevel(int onHand, int reserved) { int available(); }`
  - `class Inventory`
    - `void open(Collection<Long> variantIds)`: 수량 0인 재고 행 생성. 호출한 쪽의 트랜잭션이 필수다(`Propagation.MANDATORY`).
    - `Map<Long, StockLevel> levels(Collection<Long> variantIds)`
    - `StockLevel receive(long variantId, int quantity, String reason, Long adminId)`: 예시 데이터는 `adminId`가 `null`
- API (모두 `/api/admin/stocks/{variantId}`):
  - `POST /receipts` `{quantity: 1~10000, reason}` → 200 `{onHand, reserved, available}`
  - `POST /adjustments` `{quantity: -10000~10000, 0 제외, reason}` → 200, 같은 응답
  - `GET /changes?page=&pageSize=` → 최신순 `{items: [{id, type, quantity, onHandAfter, reason, adminId, createdAt}], page, pageSize, totalCount}`
- 오류: `STOCK_NOT_FOUND` 404, `STOCK_NOT_ENOUGH` 409

**테이블**
- `stock`: `variant_id bigint` 기본 키(자동 증가 아님), `on_hand int`, `reserved int`, `check (reserved >= 0 and on_hand >= reserved)`
- `stock_change`: `id`, `variant_id`, `type varchar(20)`(`RECEIPT`, `ADJUSTMENT`), `quantity int`, `on_hand_after int`, `reason varchar(200)`, `admin_id bigint null`, `created_at datetime(6)`, FK는 `stock`에만, 인덱스 `(variant_id, id)`

선점 이력에 필요한 칸은 1-3에서 추가한다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `입고하면_재고가_늘고_이력이_남는다` | 0 → 입고 10 → `onHand=10`, 이력에 `RECEIPT`, 10, `onHandAfter=10`, 사유, 관리자 ID |
| `조정하면_증감량만큼_바뀐다` | 10에서 -3 → 7, 이력 `ADJUSTMENT`, -3, 7 |
| `선점한_수량보다_적게_줄일_수_없다` | `on_hand=5, reserved=3`에서 -3 → 409 `STOCK_NOT_ENOUGH`, 재고와 이력은 그대로. -2 → 200 |
| `동시에_입고해도_수량이_맞는다` | 1개씩 동시 20건 → 20, 이력의 `on_hand_after`는 1~20이 한 번씩 |
| `동시에_줄여도_음수가_되지_않는다` | 재고 5에서 -1 동시 10건 → 200 5건, 409 5건, 재고 0 |
| `잘못된_수량과_빈_사유는_거절한다` | 입고 0, -1, 10001, 조정 0, 공백 사유, 201자 사유 → 400, `errors[].field` |
| `없는_옵션은_404다` | 입고, 조정, 이력 모두 `STOCK_NOT_FOUND` |
| `이력은_최신순으로_나눠_조회한다` | 3건을 `pageSize=2`로 조회 → 2건, 1건, `totalCount=3` |
| `잘못된_페이지_조건은_입력_오류다` | `page` -1, 100001, `abc`, `pageSize` 0, 61 → 400, 메시지에 영문 변환 오류가 없음 |
| `이미_있는_재고_행은_덮어쓰지_않는다` | 같은 ID로 `open` → 예외, 재고는 그대로 |
| `고객은_재고를_바꿀_수_없다` | 403 `ACCESS_DENIED` |
| `트랜잭션_없이_재고_행을_만들_수_없다` | `Inventory.open` → `IllegalTransactionStateException` |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*StockTest'` → FAIL
- [x] **Step 3: 구현한다.** `StockRepository.findByIdForUpdate`는 `MemberRepository`와 같은 방식의 `PESSIMISTIC_WRITE`다. 수량 규칙은 `Stock.receive(int)`, `Stock.adjust(int)`에 둔다. 재고 변경과 이력 저장은 한 트랜잭션이다. `Inventory`는 `StockService`에 위임한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(inventory): 재고 입고와 조정 추가` 후 병합

### Task 2: 상품 등록과 판매 상태

**브랜치:** `feature/catalog-product`

**Files:**
- Create: `db/migration/V5__product.sql`, `catalog/domain/{Product,ProductDetails,ProductVariant,ProductRepository,ProductSpecifications,Category,Size,KitType,ProductStatus,CatalogErrorCode}.java`, `catalog/application/ProductAdminService.java`, `catalog/web/{ProductAdminController,Season}.java`
- Modify: `IntegrationTest.java`, `StockTest.java`
- Test: `catalog/ProductAdminTest.java`, 테스트 도우미 `TestLogin.java`, `Concurrently.java`

**Interfaces:**
- Consumes: `Inventory.open`, `Inventory.levels`
- Produces:
  - `record ProductDetails(String name, String description, int price, Integer salePrice, Set<Category> categories, String season, KitType kitType, Integer markingPrice)`
  - `ProductAdminService`: `long create(ProductDetails details, Set<Size> sizes)`, `void change(long productId, ProductDetails details)`, `void addSize(long productId, Size size)`, `void changeStatus(long productId, ProductStatus status)`
  - `ProductSpecifications.hasStatus(ProductStatus)`, `nameContains(String)`: 목록 조건. Task 6에서도 쓴다.
  - `@Season`: 시즌 형식 검사
  - 테스트용 `TestLogin.loginOnly(Role)`, `Concurrently.send(int, Request)`
  - `ProductRepository.findByIdForUpdate(long id)`: 상품을 바꾸는 모든 요청이 상품 행을 먼저 잠근다.
- API (모두 `/api/admin/products`):
  - `POST` `ProductDetails 항목 + sizes(1개 이상)` → 201, 상세 응답
  - `PUT /{id}` `ProductDetails 항목` → 200, 상세 응답. `sizes`를 보내면 400
  - `POST /{id}/variants` `{size}` → 201, 상세 응답
  - `PUT /{id}/status` `{status}` → 200, 상세 응답
  - `GET /{id}` → 상세 응답 `{id, status, ...ProductDetails 항목, variants: [{id, size, onHand, reserved, available}], createdAt}`
  - `GET ?status=&q=&page=&pageSize=` → 최신순 `{items: [{id, name, price, salePrice, status, createdAt}], page, pageSize, totalCount}`
- 오류: `PRODUCT_NOT_FOUND` 404, `SIZE_DUPLICATED` 409, `PRODUCT_STATUS_NOT_CHANGEABLE` 409, `SALE_PRICE_INVALID` 400, `KIT_INFO_INVALID` 400, `MARKING_NOT_ALLOWED` 400

**테이블**
- `product`: `id`, `name varchar(100)`, `description varchar(2000)`, `price int`, `sale_price int null`, `selling_price int`(`coalesce(sale_price, price)`로 만드는 저장된 생성 칸), `status varchar(20)`, `season varchar(7) null`, `kit_type varchar(20) null`, `marking_price int null`, `created_at`, `check (sale_price < price)`, 인덱스 `(status, selling_price)`
- `product_category`: 기본 키 `(product_id, category)`, 인덱스 `(category, product_id)`
- `product_variant`: `id`, `product_id`, `size varchar(20)`, 고유 `(product_id, size)`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `상품을_등록하면_준비_중이고_사이즈별_재고는_0이다` | 201, `status=DRAFT`, `variants`마다 `onHand=0`, DB `stock` 행 수 = 사이즈 수 |
| `사이즈는_정해진_순서로_보여준다` | `XL, S, M`으로 등록 → `S, M, XL` |
| `상품_정보를_수정한다` | 분류 교체 포함. 사이즈와 상태는 그대로 |
| `할인가를_넣고_뺀다` | 정가 8000, 할인가 4000 → 응답에 둘 다 있음. `salePrice=null`로 수정 → `null` |
| `할인가는_정가보다_낮아야_한다` | 정가와 같음, 더 높음, 정가를 기존 할인가 아래로 수정 → 400 `SALE_PRICE_INVALID`. 0 → 400 `INVALID_INPUT` |
| `사이즈를_추가하면_재고_행도_생긴다` | 201, 새 옵션 `onHand=0` |
| `이미_있는_사이즈는_추가할_수_없다` | 409 `SIZE_DUPLICATED`. 같은 사이즈를 동시에 5건 추가 → 1건만 201 |
| `유니폼은_시즌과_종류가_필요하다` | `KIT`에 둘 중 하나라도 없음, `KIT`가 아닌데 있음 → 400 `KIT_INFO_INVALID` |
| `시즌은_이어지는_두_해여야_한다` | `2026-27`, `2099-00` 가능. `2026-28`, `26-27` → 400 `INVALID_INPUT` |
| `유니폼이_아니면_마킹할_수_없다` | 400 `MARKING_NOT_ALLOWED` |
| `정해진_상태로만_바꿀_수_있다` | `DRAFT→ON_SALE→STOPPED→ON_SALE` 가능. `DRAFT→STOPPED`, `ON_SALE→DRAFT`, 같은 상태 → 409 |
| `잘못된_입력은_항목별로_알려준다` | 빈 이름, 101자 이름, 2001자 설명, 가격 0과 1000001, 빈 분류, 빈 사이즈, `markingPrice` 0과 10001 → 400 |
| `관리자_목록은_모든_상태를_보여주고_상태로_거른다` | 필터 없음 3건, `status=DRAFT` 1건 |
| `잘못된_목록_조건은_입력_오류다` | `status=NONE`, `page=-1`, `pageSize=61` → 400 `INVALID_INPUT`, `errors[].message`에 영문 변환 오류가 없음 |
| `긴_검색어는_거절한다` | 51자 `q` → 400 |
| `없는_상품은_404다`, `고객은_상품을_관리할_수_없다` | 404 `PRODUCT_NOT_FOUND`, 403 `ACCESS_DENIED` |

- [x] **Step 2:** `--tests '*ProductAdminTest'` → FAIL
- [x] **Step 3: 구현한다.** 분류와 사이즈는 `Product`의 컬렉션이다. 등록과 사이즈 추가는 옵션 저장 직후 같은 트랜잭션에서 `Inventory.open`을 호출한다. 할인가, 유니폼, 마킹 규칙은 `Product`에서 검사한다. 목록 조건은 `@Valid` record로 받고, 페이지 조건은 `PageQuery`를 함께 받는다. `q`는 이름 부분 일치이며 `%`, `_`, `\`를 이스케이프한다.
- [x] **Step 4:** 같은 명령 → PASS, `--tests '*ModularityTest'` → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(catalog): 상품 등록과 판매 상태 추가` 후 병합

### Task 3: 시즌별 선수 명단

**브랜치:** `feature/catalog-player`

**Files:**
- Create: `db/migration/V6__player.sql`, `catalog/domain/{Player,PlayerRepository}.java`, `catalog/application/PlayerService.java`, `catalog/web/{PlayerAdminController,SeasonQuery}.java`, `common/ConstraintViolations.java`
- Modify: `CatalogErrorCode.java`, `MemberService.java`, `docs/backlog.md`
- Test: `catalog/PlayerAdminTest.java`

**Interfaces:**
- Produces: `PlayerService.list(String season)` → 번호순 `List<Player>`, `Player PlayerService.add(String season, String name, int number)`
  - `ConstraintViolations.isViolationOf(DataIntegrityViolationException, String constraintName)`: 제약 위반을 오류 코드로 바꿀 때 쓴다. 가입의 이메일 중복 검사도 이것을 쓴다.
  - `SeasonQuery`: 시즌이 필수인 목록의 조건
- API (모두 `/api/admin/players`): `GET ?season=`(필수), `POST` `{season, name, number}` 201, `PUT /{id}` `{name, number}` 200, `DELETE /{id}` 204. 응답 항목은 `{id, season, name, number}`
- 오류: `PLAYER_NOT_FOUND` 404, `PLAYER_NUMBER_DUPLICATED` 409

**테이블 `player`:** `id`, `season varchar(7)`, `name varchar(20)`, `number int`, 고유 `(season, number)`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `시즌별로_번호순으로_조회한다` | 다른 시즌의 선수는 나오지 않음 |
| `같은_시즌에_같은_번호는_등록할_수_없다` | 추가와 수정 모두 409. 다른 시즌이면 201. 동시 5건 → 1건만 201 |
| `이름과_번호_규칙을_지킨다` | `O'NEIL`, `SMITH-JONES`, `VAN DIJKE`, 1, 99 가능. 소문자, 한글, 숫자, 21자, 공백만, 하이픈만, 0, 100 → 400 |
| `시즌_없이_조회하면_입력_오류다` | 400 `INVALID_INPUT` |
| `선수를_수정하고_삭제한다` | 200, 204, 이후 404 `PLAYER_NOT_FOUND` |

- [x] **Step 2:** `--tests '*PlayerAdminTest'` → FAIL
- [x] **Step 3: 구현한다.** 번호 중복은 가입의 이메일 중복처럼 고유 제약 위반을 오류 코드로 바꾼다. 수정은 `saveAndFlush`로 위반을 서비스 안에서 확인한다. 시즌 형식 검사는 Task 2의 것을 함께 쓴다. `docs/backlog.md`에 마킹 직접 입력 검사(12자, 1~99, 이름과 번호 모두 필수)와 배지 선택(최대 하나, 상품에 연결된 배지만, 이름·번호 없이 가능)을 1-3에서 볼 항목으로 적는다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(catalog): 시즌별 선수 명단 추가` 후 병합

### Task 4: 시즌별 배지와 상품 연결

**브랜치:** `feature/catalog-badge`

**Files:**
- Create: `db/migration/V7__badge.sql`, `catalog/domain/{Badge,BadgeRepository}.java`, `catalog/application/BadgeService.java`, `catalog/web/BadgeAdminController.java`
- Modify: `Product.java`, `ProductAdminService.java`, `ProductAdminController.java`, `CatalogErrorCode.java`, `ProductAdminTest.java`, `PlayerAdminTest.java`
- Test: `catalog/BadgeAdminTest.java`, 테스트 도우미 `catalog/CatalogTables.java`

**Interfaces:**
- Produces:
  - `Badge BadgeService.add(String season, String name, int price)`
  - 테스트용 `CatalogTables.clear(JdbcTemplate)`: 상품과 재고 테이블을 모두 비운다. 이후 작업에서 테이블을 더하면 여기에도 더한다.
  - `void ProductAdminService.changeBadges(long productId, Set<Long> badgeIds)`
  - 관리자 상세 응답에 `badges: [{id, name, price}]` 추가. ID 순서
- API:
  - `/api/admin/badges`: `GET ?season=`(필수), `POST` `{season, name, price}` 201, `PUT /{id}` `{name, price}` 200, `DELETE /{id}` 204. 응답 항목은 `{id, season, name, price}`
  - `PUT /api/admin/products/{id}/badges` `{badgeIds}` → 200, 상세 응답. 보낸 목록으로 교체하며 빈 목록은 모두 해제
- 오류: `BADGE_NOT_FOUND` 404, `BADGE_NAME_DUPLICATED` 409, `BADGE_IN_USE` 409, `BADGE_NOT_ALLOWED` 400(`KIT`가 아니거나 시즌이 다름), `BADGE_SEASON_MISMATCH` 409(연결된 채로 시즌이나 `KIT` 변경)

**테이블**
- `badge`: `id`, `season varchar(7)`, `name varchar(50)`, `price int`, 고유 `(season, name)`
- `product_badge`: 기본 키 `(product_id, badge_id)`, 두 칸 모두 FK

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `시즌별_배지를_관리한다` | 추가, 시즌별 조회, 수정, 삭제. 다른 시즌의 배지는 나오지 않음 |
| `같은_시즌에_같은_이름은_등록할_수_없다` | 추가와 수정 모두 409. 다른 시즌이면 201 |
| `잘못된_배지_입력은_거절한다` | 빈 이름, 51자 이름, 금액 0과 10001, 잘못된 시즌 → 400 `INVALID_INPUT` |
| `유니폼에_배지_두_종류를_연결하고_교체한다` | 2개 → 1개 → 빈 목록이 상세 응답에 반영됨 |
| `이름_번호_마킹이_안_되는_유니폼에도_배지를_연결한다` | `markingPrice=null` → 200 |
| `다른_시즌이나_유니폼이_아닌_상품에는_연결할_수_없다` | 400 `BADGE_NOT_ALLOWED`, 기존 연결은 그대로 |
| `없는_배지는_연결할_수_없다` | 404 `BADGE_NOT_FOUND`, 기존 연결은 그대로 |
| `연결된_배지는_삭제할_수_없다` | 409 `BADGE_IN_USE`. 연결을 풀면 204 |
| `연결과_삭제가_겹쳐도_서버_오류가_나지_않는다` | 동시에 요청 → 연결 200·삭제 409 또는 삭제 204·연결 404 |
| `배지가_연결된_상품은_시즌을_바꿀_수_없다` | 시즌 변경과 `KIT` 해제 → 409 `BADGE_SEASON_MISMATCH`. 다른 정보 수정은 200 |

- [x] **Step 2:** `--tests '*BadgeAdminTest'` → FAIL
- [x] **Step 3: 구현한다.** 이름 중복은 고유 제약 위반을 오류 코드로 바꾼다. 연결과 삭제는 모두 배지 행을 먼저 잠가, 동시에 요청해도 삭제된 배지가 연결되지 않게 한다. 연결 규칙은 `Product`에서 검사한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(catalog): 시즌별 배지와 상품 연결 추가` 후 병합

### Task 5: 상품 이미지

**브랜치:** `feature/catalog-image`

**Files:**
- Create: `db/migration/V8__product_image.sql`, `catalog/domain/ProductImage.java`, `catalog/image/{ImageStorage,ImageProperties,ImageWebConfig}.java`, `catalog/application/ProductImageService.java`
- Modify: `Product.java`, `ProductAdminController.java`, `CatalogErrorCode.java`, `ApiExceptionHandler.java`, `CommonErrorCode.java`, `SecurityConfig.java`, `application.yaml`, `application-local.yaml`, `.gitignore`, `IntegrationTest.java`, `ProductAdminTest.java`, `CatalogTables.java`, `ProductAdminService.java`
- Test: `catalog/ProductImageTest.java`

**Interfaces:**
- Produces:
  - `ImageStorage`: `String store(byte[] content)`(파일 이름 반환), `void delete(String fileName)`, `static String urlOf(String fileName)`
  - `ProductImage ProductImageService.add(long productId, byte[] content)`
  - 테스트용 `CatalogTables.addImage(JdbcTemplate, long productId)`: 판매할 수 있도록 이미지 행만 넣는다.
  - 관리자 상세 응답에 `images: [{id, url}]` 추가. `url`은 `/images/{파일 이름}`
- 설정: `store.images.directory`(필수). `local`은 `./.local/images`, 테스트는 `build/test-images/{무작위 이름}`
- API (모두 `/api/admin/products/{id}/images`): `POST` multipart `file` 201 `{id, url}`, `DELETE /{imageId}` 204, `PUT /order` `{imageIds}` 204
- 공개 API: `GET /images/{파일 이름}`
- 오류: `IMAGE_INVALID` 400, `IMAGE_ORDER_INVALID` 400, `IMAGE_NOT_FOUND` 404, `IMAGE_LIMIT_EXCEEDED` 409, `IMAGE_REQUIRED` 409, 공통 `FILE_TOO_LARGE` 413

**테이블 `product_image`:** `id`, `product_id`, `file_name varchar(50)` 고유, `sort_order int`, 인덱스 `(product_id, sort_order)`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `올린_이미지를_로그인_없이_볼_수_있다` | PNG, JPEG → 201, `url` 요청 200, 같은 내용, 맞는 `Content-Type` |
| `이미지가_아닌_파일은_거절한다` | 이름이 `a.png`이고 `Content-Type`이 `image/png`인 HTML, SVG, GIF, 빈 파일 → 400 `IMAGE_INVALID`, 폴더에 파일이 남지 않음 |
| `너무_큰_이미지는_거절한다` | 5MB 초과 → 413 `FILE_TOO_LARGE`(실제 HTTP 요청으로 확인), 4001px → 400 `IMAGE_INVALID` |
| `아홉_번째_이미지는_거절한다` | 409. 7장일 때 동시 3건 → 총 8장, 폴더의 파일도 8개 |
| `이미지_순서를_바꾼다` | 상세 응답의 순서가 바뀜. ID가 빠지거나 겹치거나 다른 상품의 것이면 400 `IMAGE_ORDER_INVALID` |
| `이미지를_지우면_파일도_지운다` | 204, `url` 요청 404 |
| `다른_상품의_이미지는_지울_수_없다` | 404 `IMAGE_NOT_FOUND`, 파일은 그대로 |
| `이미지가_없으면_판매할_수_없다` | `ON_SALE`로 변경 → 409 `IMAGE_REQUIRED` |
| `판매_중인_상품의_마지막_이미지는_지울_수_없다` | 409 `IMAGE_REQUIRED` |
| `저장_폴더_밖의_파일은_볼_수_없다` | `/images/..%2F` 형태의 요청 → 200이 아님 |

- [x] **Step 2:** `--tests '*ProductImageTest'` → FAIL
- [x] **Step 3: 구현한다.**
  - 형식과 크기는 `ImageIO`의 `ImageReader`로 머리 부분만 읽어 확인한다. 파일 이름은 `UUID` + 확인한 형식의 확장자다. 사용자가 보낸 이름은 쓰지 않는다.
  - 추가: 파일을 먼저 저장하고 같은 트랜잭션에서 DB에 기록한다. 롤백되면 파일을 지운다. 삭제: DB 커밋 뒤 파일을 지운다. 그사이 서버가 멈추면 쓰지 않는 파일이 남을 수 있지만, 없는 파일을 가리키는 상품은 생기지 않는다.
  - `spring.servlet.multipart.max-file-size=5MB`, `max-request-size=6MB`. 용량을 넘긴 요청도 오류 응답을 받을 수 있도록 `server.tomcat.max-swallow-size=20MB`로 늘린다. 용량 초과와 `file`이 빠진 요청도 `code`가 있는 오류로 바꾼다.
  - `GET /images/**`를 허용한다. Task 2의 상태 테스트는 이미지를 넣은 뒤 판매하도록 고친다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(catalog): 상품 이미지 관리 추가` 후 병합

### Task 6: 고객용 상품 목록, 검색, 상세

**브랜치:** `feature/catalog-browse`

**Files:**
- Create: `catalog/application/ProductQueryService.java`, `catalog/web/ProductController.java`, `catalog/domain/ProductSort.java`
- Modify: `Product.java`, `ProductImage.java`, `ProductVariant.java`, `ProductRepository.java`, `ProductSpecifications.java`, `SecurityConfig.java`
- Test: `catalog/ProductBrowseTest.java`

**Interfaces:**
- Consumes: `Inventory.levels`, `PlayerRepository.findBySeasonOrderByNumber`
- API (로그인 없이 허용):
  - `GET /api/products?category=&size=&kitType=&q=&sort=&page=&pageSize=` → `{items: [{id, name, price, salePrice, imageUrl, soldOut}], page, pageSize, totalCount}`
  - `GET /api/products/{id}` → `{id, name, description, price, salePrice, categories, season, kitType, images: [url], variants: [{id, size, soldOut}], marking, badges: [{id, name, price}]}`
  - `marking`은 이름·번호를 마킹할 수 없으면 `null`, 가능하면 `{price, players: [{id, name, number}]}`

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `로그인하지_않아도_판매_중인_상품만_보인다` | 상태별 1건씩 → 목록 1건, 나머지 상세는 404 `PRODUCT_NOT_FOUND` |
| `분류와_사이즈와_유니폼_종류로_거른다` | 각 조건과 세 조건을 합친 결과. 여러 분류에 속한 상품도 한 번만 나옴 |
| `상품명_일부로_검색한다` | `홈`, 대소문자가 다른 `HOME`, 앞뒤 공백. 공백만 있으면 전체 |
| `특수_문자는_글자_그대로_검색한다` | `%` → 이름에 `%`가 있는 상품만. `_`와 `\`도 같음 |
| `최신순과_가격순으로_정렬한다` | 세 정렬의 ID 순서. 정가 8000·할인가 4000인 상품은 정가 5000인 상품보다 싼 것으로 정렬 |
| `할인_중인_상품은_정가와_할인가를_함께_보여준다` | 목록과 상세 모두. 할인하지 않으면 `salePrice=null` |
| `가격이_같아도_페이지_사이에_겹치거나_빠지지_않는다` | 같은 가격 5건을 `pageSize=2`로 조회 → 서로 다른 5건 |
| `모든_사이즈가_없어야_목록에서_품절이다` | 일부만 품절 `false`, 전부 품절 `true`. 전량 선점된 사이즈도 품절 |
| `상세에서_사이즈별_품절을_보여주고_수량은_숨긴다` | `soldOut` 값, 본문에 `onHand`, `available` 없음 |
| `마킹_가능한_유니폼은_그_시즌_선수를_보여준다` | 가격과 해당 시즌 선수만. 마킹 불가면 `marking=null` |
| `연결된_배지를_보여준다` | 배지 2개의 이름과 금액, 연결이 없으면 빈 목록, `marking=null`이어도 보임 |
| `잘못된_조건은_입력_오류다` | `category=NONE`, `sort=NAME`, `page=-1`, `pageSize=0`, 51자 `q` → 400 `INVALID_INPUT` |
| `상품이_늘어도_쿼리_수가_같다` | 상품 2건과 20건의 목록 조회에서 Hibernate `Statistics`의 실행 문장 수가 같음 |

- [x] **Step 2:** `--tests '*ProductBrowseTest'` → FAIL
- [x] **Step 3: 구현한다.** 조건은 `JpaSpecificationExecutor`로 있는 것만 더한다. 분류와 사이즈는 `exists` 하위 쿼리를 써서 중복 행을 만들지 않는다. `Product`에 `selling_price`를 읽기 전용으로 매핑해 가격순 정렬에 쓰고, 정렬은 항상 ID로 끝낸다. 낮은 가격순은 ID도 오름차순으로 해서 `(status, selling_price)` 인덱스 순서를 그대로 쓴다. 이미지와 사이즈는 조회한 상품 ID로 한 번씩 묶어 가져온다. `GET /api/products/**`를 허용한다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(catalog): 상품 목록과 상세 조회 추가` 후 병합

### Task 7: 예시 상품

**브랜치:** `feature/catalog-seed`

**Files:**
- Create: `catalog/seed/{LocalCatalogSeeder,SampleImage}.java`
- Modify: `application.yaml`, `ApiExceptionHandler.java`(아래 최종 검토)
- Test: `catalog/LocalCatalogSeederTest.java`

**Interfaces:**
- Consumes: `ProductAdminService`, `ProductImageService`, `PlayerService`, `BadgeService`, `Inventory.receive`

**예시 데이터:** 2026-27 시즌의 에버튼 선수 11명과 결정 표의 배지 2종. 배지는 예시 유니폼 모두에 연결한다. 상품 12건은 모든 분류와 유니폼 종류를 하나 이상 포함하고, 판매 중 10건, 준비 중 1건, 판매 중지 1건이다. 전체 품절 상품과 일부 사이즈만 품절인 상품을 하나씩 둔다. 클리어런스 상품에는 모두 할인가를 넣는다. 이미지는 단색 배경과 유니폼, 머플러, 머그컵 도형을 Java2D로 그려 만든다. 중간에 실패하면 일부만 남지 않도록 한 트랜잭션에서 만든다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `로컬에서는_예시_상품을_한_번만_만든다` | 두 번 실행해도 상품 12건, 선수 11명, 배지 2종. 위 상태별 건수, 품절과 할인 구성 |
| `예시_상품은_모든_분류와_유니폼_종류를_포함한다` | `Category`, `KitType`의 모든 값 |
| `기본_프로필에는_예시_상품_생성기가_없다` | `LocalCatalogSeeder` 빈이 없음 |

- [x] **Step 2:** `--tests '*LocalCatalogSeederTest'` → FAIL
- [x] **Step 3: 구현한다.** `@Profile("local")` `ApplicationRunner`다. 상품이 하나라도 있으면 아무것도 하지 않는다. 리포지토리 대신 위 서비스를 호출해 업무 규칙과 재고 이력을 그대로 거친다.
- [x] **Step 4:** 같은 명령 → PASS, `./gradlew build` → 성공
- [x] **Step 5:** 로컬에서 실행해 목록, 상세, 이미지가 로그인 없이 열리고, 예시 관리자로 입고하면 품절이 풀리는지 확인
- [x] **Step 6: 커밋** `feat(catalog): 로컬 예시 상품 추가` 후 병합하고 푸시. CI 성공 확인.

### 최종 검토에서 고친 것

- 소수로 보낸 금액과 수량(`79.99` → 79), 숫자로 보낸 enum(`1` → `ON_SALE`)을 다른 값으로 저장하지 않고 400으로 거절한다.
- 형식이 깨진 업로드 요청에 500이 아닌 400으로 응답한다.
- 가격이 같은 상품의 페이지 테스트가 순서까지 확인하게 한다.
