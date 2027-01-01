# 카테고리 구조 개편 구현 계획

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

- 상태: 완료 (2027-01-01 승인, 같은 날 구현). 실행 방식은 직접 구현(`superpowers:executing-plans`)

**Goal:** 관리자가 카테고리를 관리하고, 고객은 메뉴로 들어가 카테고리에 맞는 필터로 상품을 찾는다.

**Architecture:** 카테고리는 `catalog` 모듈의 엔티티로 만들고, 묶음·상품 유형·대상은 코드의 enum으로, 메뉴는 화면 코드의 조건 조합으로 고정한다. 상품은 카테고리 하나를 참조하고, 시즌·마킹·배지 규칙은 카테고리의 상품 유형으로 판단한다. 카테고리와 필터의 값은 별도 API가 계산하고, 화면은 받은 값만 보여준다.

**Tech Stack:** 지금 쓰는 것만 쓴다. Java 25, Spring Boot 4.2.1, JPA, Flyway, MySQL 9.7, Testcontainers, Next.js 16.5.3, Vitest, Playwright

**Spec:** `docs/superpowers/specs/2027-01-01-category-restructure-design.md`

## 결정

### 이 계획에서 승인받은 결정 (2027-01-01)

| 항목 | 결정 | 고르지 않은 안 | 이유 |
|---|---|---|---|
| A. 필터의 값을 구하는 방법 | 항목마다 `select distinct` 쿼리 하나씩, 모두 4개. Task 5에서 클리어런스 상품이 있는지 확인하는 쿼리 1개를 더했다 | 조건에 맞는 상품을 모두 읽어 메모리에서 집계: 쿼리는 적지만 상품이 늘수록 느려짐 | 항목마다 적용할 조건이 다르고, 쿼리 수가 상품 수와 관계없이 같다 |
| B. 카테고리 동시 변경 | 배지처럼 `category_list` 한 행을 먼저 잠가 차례로 처리 | 고유 제약만 사용: 코드는 적지만 순서 번호가 겹치거나 교착될 수 있음 | 관리자가 가끔 하는 작업이라 기다려도 되고, 이미 쓰는 방식이다 |
| C. 브랜치 | `feature/category` 하나에서 Task별로 커밋하고 마지막에 한 번 병합 | Task마다 병합: 단위는 작지만 API만 바뀐 동안 `develop`의 고객 화면이 깨짐 | 상품 API의 형태가 바뀌어 화면과 함께 병합해야 한다 |

### 구현 방식으로 정한 것

| 항목 | 내용 | 이유 |
|---|---|---|
| 처음 넣는 카테고리의 ID | 마이그레이션에서 설계 문서의 순서대로 1~26을 직접 지정 | 데이터 이전과 테스트에서 같은 값을 쓸 수 있다. 예시 데이터는 이름이 바뀌었을 수 있어 묶음과 이름으로 찾고, 없으면 만든다 |
| 이름 중복 | MySQL의 기본 비교를 따라 `Shirts`와 `shirts`를 같은 이름으로 본다 | 고객에게 같은 이름으로 보인다 |
| 인덱스 | `product (category_id, status)`만 추가 | 외래 키에도 필요하다. 대상과 클리어런스는 값의 종류가 적어 4단계에서 측정한 뒤 정한다 |
| 클리어런스 | DB에도 검사 제약을 둔다 | 할인가가 정가보다 낮은지 검사하는 기존 방식과 같다 |
| 이미 고른 필터 값 | 필터 API가 결과에 포함한다. 없는 카테고리 ID는 제외한다 | 화면이 이름을 알 수 있고, 제목에도 쓸 수 있다 |

백로그 확인: 이번 작업 때 처리할 항목은 없다.

## Global Constraints

- 오류와 검증 문구, 예시 데이터, 화면 문구는 영국식 영어로 쓴다. 주석과 테스트 이름은 한국어로 쓴다.
- 묶음은 `Kits`, `Training`, `Clothing`, `Retro`, `Accessories` 순서다. 메뉴는 `Kits`, `Training`, `Men`, `Women`, `Kids`, `Retro`, `Accessories`, `Clearance` 순서다.
- `packages/api-client`의 `openapi.json`과 `schema.d.ts`는 `npm run api:generate`로만 바꾼다.
- API의 요청·응답 타입 이름은 백엔드 전체에서 겹치지 않아야 한다.
- 캐시를 넣지 않고, 새 라이브러리도 더하지 않는다.
- 이미 적용한 마이그레이션 `V1`~`V20`은 고치지 않는다.
- 개발용 DB를 비우거나 볼륨을 지우는 일은 사용자에게 먼저 묻는다.
- 커밋과 병합은 제목과 메시지를 먼저 승인받고, 커밋마다 `docs/progress.md`를 함께 갱신한다.

## Review Focus

1. 예전 주소 `/products?category=KIT`: 오류 없이 전체 상품을 보여줌 (Task 4)
2. 보고 있던 카테고리가 삭제된 주소: 오류 화면 대신 `No products found.`를 보여줌 (Task 3, 4)
3. `/products?group=KITS&category=4`처럼 어긋난 조건: 묶음을 빼고 카테고리의 상품을 보여줌 (Task 5에서 `menu=WOMEN&audience=MEN`을 대체)
4. 같은 이름이 있는 묶음으로 카테고리를 옮김: 409로 거절하고 원래 묶음에 남음 (Task 1)
5. 클리어런스를 켜둔 채 할인가만 지움: 400으로 거절하고 기존 값을 유지함 (Task 2)

## 파일 구조

백엔드의 기준 경로는 `apps/internal/service/apps/api/src`, 자바 파일은 그 아래 `main/java/com/notrevefc/store/catalog`다. 화면의 기준 경로는 `apps/internal/client/apps/web`이다.

| 파일 | 책임 |
|---|---|
| `domain/Category.java` | 카테고리 엔티티. 지금의 같은 이름 enum을 대체한다 |
| `domain/{CategoryGroup,ProductType,Audience}.java` | 코드에 고정한 묶음, 상품 유형, 대상 |
| `domain/CategoryRepository.java`, `application/CategoryService.java` | 카테고리 조회, 잠금, 관리 |
| `web/CategoryAdminController.java` | 관리자 API |
| `application/ProductFilterQuery.java` | 조건에 맞는 상품에 있는 값을 찾는 쿼리 |
| `db/migration/V21__category.sql`, `V22__product_category_id.sql` | 카테고리와 기본 데이터, 상품 이전 |
| 화면의 `src/features/catalog/product-filters.tsx` | 받은 필터 값을 보여줌 |
| 화면의 `src/features/catalog/menus.ts` | 메뉴의 이름과 조건 조합 |

---

### Task 1: 카테고리 관리 API

**브랜치:** `develop`에서 `feature/category`를 만든다.

**Files:**
- Create: `domain/{Category,CategoryGroup,ProductType,CategoryRepository}.java`, `application/CategoryService.java`, `web/CategoryAdminController.java`, `main/resources/db/migration/V21__category.sql`
- Modify: `domain/CatalogErrorCode.java`, 테스트의 `StoreTables.java`. 기존 enum `Category`는 Task 2에서 지울 때까지 `LegacyCategory`로 이름만 바꾼다.
- Test: `test/java/com/notrevefc/store/catalog/CategoryAdminTest.java`

**Interfaces:**
- `enum CategoryGroup { KITS, TRAINING, CLOTHING, RETRO, ACCESSORIES }`
- `enum ProductType { KIT_SHIRT, KIT_OTHER, GENERAL }`에 `boolean isKit()`(앞의 두 값)과 `boolean isCustomisable()`(`KIT_SHIRT`만)
- `Category`: `getId()`, `getGroup()`, `getName()`, `getProductType()`, `getSortOrder()`. 유형을 바꾸는 메서드는 두지 않는다.
- `CategoryRepository`: `lockList()`, `findByIdForUpdate(long)`, `findByIdForShare(long)`(`PESSIMISTIC_READ`, Task 2에서 사용)
- `CategoryService`: `List<Category> list()`, `Category add(CategoryGroup, String name, ProductType)`, `Category change(long id, CategoryGroup, String name)`, `void changeOrder(CategoryGroup, List<Long> categoryIds)`, `void delete(long id)`
- 응답 `AdminCategoryResponse(long id, CategoryGroup group, String name, ProductType productType)`

**테이블 `category`:** `id`, `category_group varchar(20)`, `name varchar(50)`, `product_type varchar(20)`, `sort_order int`, 고유 제약 `uk_category_group_name (category_group, name)`. 잠금용 `category_list`는 `V12__badge_list.sql`과 같은 형태다. 26개를 ID 1~26으로 넣고 `sort_order`는 묶음마다 0부터 매긴다.

| 오류 코드 | 상태 | 문구 |
|---|---|---|
| `CATEGORY_NOT_FOUND` | 404 | Category not found. |
| `CATEGORY_NAME_DUPLICATED` | 409 | This group already has a category with this name. |
| `CATEGORY_IN_USE` | 409 | Categories with products cannot be deleted. |
| `CATEGORY_ORDER_INVALID` | 400 | Please include every category in the group exactly once. |

- [x] **Step 1: 실패하는 테스트를 작성한다.** `StoreTables.clear`는 상품을 지운 뒤 ID가 26보다 큰 카테고리를 지우고 기본 카테고리의 `sort_order`를 `id`로 되돌린다. 이름, 묶음 변경과 삭제는 테스트에서 추가한 카테고리로만 확인한다.

| 테스트 | 확인 |
|---|---|
| `처음에는_정해진_카테고리_26개가_있다` | 묶음별 개수 3, 3, 7, 2, 11. `KIT_SHIRT`는 Kits의 Shirts 하나, `KIT_OTHER`는 Kits의 Shorts와 Socks, 나머지는 `GENERAL`. 이름은 설계 문서 4장의 순서 |
| `카테고리를_관리한다` | `" Gloves "`를 추가하면 201, 이름 `Gloves`, 묶음의 맨 뒤. 이름 변경 200. 삭제 204. 삭제한 ID의 변경과 삭제는 404 |
| `다른_묶음으로_옮기면_맨_뒤에_놓는다` | 상품 유형은 그대로 |
| `같은_묶음에서는_이름이_겹칠_수_없다` | Kits에 `Shirts`, `shirts` 추가 → 409. Clothing에 `Shirts` 추가 → 201. 그것을 Kits로 이동 → 409이고 Clothing에 남음 |
| `묶음_안의_순서를_바꾼다` | Kits `[3,1,2]` → 204, 목록에 반영. 다른 묶음의 순서는 그대로 |
| `순서에는_묶음의_모든_카테고리가_한_번씩_있어야_한다` | `[1,2]`, `[1,2,2]`, `[1,2,4]`, `[1,2,3,3]` → 400 `CATEGORY_ORDER_INVALID` |
| `잘못된_입력은_항목별로_알려준다` | 빈 이름, 51자 이름, 없는 묶음, 빈 상품 유형 → 400. 50자 이름 → 201 |
| `같은_카테고리를_동시에_추가하면_한_건만_성공한다` | `Concurrently.send(5, …)` → 201 한 건, 409 네 건 |
| `고객은_카테고리를_관리할_수_없다` | 고객의 조회와 추가 → 403 |

- [x] **Step 2:** `cd apps/internal/service && ./gradlew :apps:api:test --tests '*CategoryAdminTest'` → FAIL
- [x] **Step 3: 구현한다.** 바꾸는 작업은 모두 `lockList()`를 먼저 부른다. 이름 중복은 `BadgeService`처럼 고유 제약 위반을 오류 코드로 바꾼다. 순서 API의 본문은 `{"group": "KITS", "categoryIds": [3, 1, 2]}`다. `CATEGORY_IN_USE`는 상품이 카테고리를 참조하는 Task 2에서 쓴다.
- [x] **Step 4:** `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(catalog): 카테고리 관리 추가`

### Task 2: 상품을 새 카테고리로 전환

**Files:**
- Create: `domain/Audience.java`, `main/resources/db/migration/V22__product_category_id.sql`
- Modify: `domain/{Product,ProductDetails,ProductSpecifications,ProductRepository,CatalogErrorCode}.java`, `application/{CategoryService,ProductAdminService,ProductQueryService}.java`, `web/{ProductAdminController,ProductController}.java`, `seed/LocalCatalogSeeder.java`
- Delete: `domain/LegacyCategory.java`
- Test: Create `catalog/CategoryMigrationTest.java`. Modify `TestCatalog.java`, `StoreTables.java`, `catalog/{ProductAdminTest,BadgeAdminTest,CategoryAdminTest,ProductBrowseTest,ProductImageTest,LocalCatalogSeederTest}.java`

**Interfaces:**
- Consumes: Task 1의 `Category`, `ProductType`, `CategoryRepository.findByIdForShare`
- `enum Audience { MEN, WOMEN, KIDS }`
- `ProductDetails(String name, String description, int price, Integer salePrice, long categoryId, Audience audience, boolean clearance, String season, KitType kitType, Integer markingPrice)`
- `Product(ProductDetails, Category, Set<Size>)`, `Product.change(ProductDetails, Category)`, `Product.getCategory()`
- 관리자 요청: `categories` 대신 `categoryId`(필수), `audience`(선택), `clearance`(필수). 관리자 응답: `category`(`AdminCategoryResponse`), `audience`, `clearance`
- 고객 상세: `categories` 대신 `category: CategoryOptionResponse(long id, CategoryGroup group, String name)`
- 고객 목록의 조건은 `category` 대신 `categoryId`와 `audience`를 받는다. 메뉴는 Task 3에서 더한다.
- `TestCatalog`에 `KIT_SHIRTS = 1L`, `KIT_SHORTS = 2L`, `KIT_SOCKS = 3L`, `TRAINING_TOPS = 4L`, `HEADWEAR = 16L` 상수를 둔다.

**테이블 `product`:** `category_id bigint not null`(외래 키, 인덱스 `ix_product_category_status (category_id, status)`), `audience varchar(20)`, `clearance boolean not null`, 검사 제약 `ck_product_clearance`(클리어런스면 할인가가 있어야 함). `V22`는 열을 더하고, 설계 문서 8장의 표대로 옮긴 뒤, `not null`과 제약을 걸고 `product_category`를 지운다.

| 오류 코드 | 상태 | 문구 |
|---|---|---|
| `CLEARANCE_SALE_PRICE_REQUIRED` (추가) | 400 | Clearance products must have a sale price. |
| `KIT_INFO_INVALID` (문구 변경) | 400 | Season and kit type are both required for kit products, and not allowed for others. |
| `MARKING_NOT_ALLOWED` (문구 변경) | 400 | Only kit shirts can be customised. |
| `BADGE_NOT_ALLOWED` (문구 변경) | 400 | Badges can only be linked to kit shirts. |
| `BADGE_STILL_LINKED` (문구 변경) | 409 | Please unlink all badges before moving the product out of kit shirts. |

- [x] **Step 1: 실패하는 테스트를 작성한다.** 기존 테스트의 분류 입력은 새 형식으로 바꾼다.

| 테스트 | 확인 |
|---|---|
| `CategoryMigrationTest.기존_상품을_새_카테고리로_옮긴다` | 전용 `MySQLContainer`에서 Flyway를 `V20`까지 실행하고 상품을 넣은 뒤 끝까지 실행한다. 설계 문서 8장의 7가지 경우가 모두 표대로 옮겨진다. 마킹 금액 없이 배지만 있는 `KIT`은 Kits의 Shirts. `KIT`과 `TRAINING`을 함께 가진 상품은 `KIT`을 따른다 |
| `CategoryMigrationTest.대상과_클리어런스를_옮긴다` | `MEN` 하나 → `MEN`. `MEN`과 `WOMEN` → 비움. 대상 없음 → 비움. `CLEARANCE`는 할인가가 있을 때만 켜짐 |
| `ProductAdminTest.상품_유형에_맞는_정보만_받는다` | Shirts: 시즌과 종류 필수, 마킹 가능. Socks: 시즌과 종류 필수, 마킹 금액 → `MARKING_NOT_ALLOWED`. Headwear: 시즌이나 종류 → `KIT_INFO_INVALID`, 마킹 금액 → `MARKING_NOT_ALLOWED` |
| `ProductAdminTest.카테고리를_바꿀_때도_규칙을_검사한다` | 마킹 금액이 있는 Shirts 상품을 그대로 Shorts로 이동 → 400. 마킹 금액을 비우면 200 |
| `ProductAdminTest.없는_카테고리로는_등록할_수_없다` | `categoryId` 999999 → 404 `CATEGORY_NOT_FOUND` |
| `ProductAdminTest.클리어런스에는_할인가가_필요하다` | 할인가 없이 켜서 등록 → 400. 켜진 상품의 할인가만 지움 → 400이고 기존 값 유지. 함께 끄면 200. 할인가가 있어도 꺼둘 수 있음 |
| `BadgeAdminTest` 수정 | 머플러와 양말에 배지 연결 → `BADGE_NOT_ALLOWED`. 배지를 연결한 채 Shorts로 이동 → `BADGE_STILL_LINKED`, 해제하면 200 |
| `CategoryAdminTest.상품이_있는_카테고리는_삭제할_수_없다` | 준비 중, 판매 중, 판매 중지 상품 모두 409 `CATEGORY_IN_USE`. 상품을 다른 카테고리로 옮기면 204 |
| `CategoryAdminTest.삭제와_상품_등록이_겹쳐도_하나만_성공한다` | 10번 반복. 응답은 `[201, 409]` 또는 `[204, 404]` |
| `ProductBrowseTest` 수정 | `categoryId`, `audience`, `size`, `kitType`을 각각, 그리고 함께 적용. 상세의 `category.group`은 `KITS`, `category.name`은 `Shirts` |
| `LocalCatalogSeederTest` 수정 | 상품 20개 유지. 클리어런스는 `2025-26 Training T-Shirt` 하나 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests 'com.notrevefc.store.catalog.*'` → FAIL
- [x] **Step 3: 구현한다.** 상품을 등록하거나 수정할 때는 상품 행, 카테고리 행(`findByIdForShare`) 순서로 잠근다. 삭제는 카테고리 목록과 행을 잠근 뒤 상품이 있는지 확인한다. 예시 상품은 아래처럼 옮긴다.

| 예시 상품 | 카테고리 | 대상 |
|---|---|---|
| 유니폼 6개 | Kits의 Shirts | 이름에 따라 남성 4, 여성 1, 키즈 1 |
| 반바지 4개, 양말 4개 | Kits의 Shorts, Socks | 남성 |
| Training T-Shirt, 2025-26 Training T-Shirt | Training의 Tops | 남성 |
| Training T-Shirt - Womens | Training의 Tops | 여성 |
| 1986 Retro Home Shirt | Retro의 Shirts | 남성 |
| Classic Scarf | Accessories의 Scarves & Gloves | 없음 |
| Club Mug | Accessories의 Mugs & Glassware | 없음 |

- [x] **Step 4:** `./gradlew build` → 성공. 장바구니, 주문, 결제 테스트도 통과한다.
- [x] **Step 5: 커밋** `feat(catalog): 상품의 종류, 대상, 클리어런스 분리`

### Task 3: 메뉴와 필터 조회

> 구현한 뒤 Task 5에서 `menu`를 없애고 카테고리를 찾는 조건을 바꿨다. 아래는 처음 계획이며, 지금 규칙은 Task 5와 설계 문서 6장을 따른다.

**Files:**
- Create: `domain/Menu.java`, `application/ProductFilterQuery.java`
- Modify: `domain/{ProductSpecifications,Category}.java`, `application/{ProductQueryService,CategoryService}.java`, `web/ProductController.java`, `LocalCatalogSeederTest.java`
- Test: `catalog/ProductBrowseTest.java`, Create `catalog/ProductFilterTest.java`

**Interfaces:**
- `enum Menu { KITS, TRAINING, MEN, WOMEN, KIDS, RETRO, ACCESSORIES, CLEARANCE }`. 값마다 상품 조건 하나를 가진다.
- `ProductCondition(Menu menu, Long categoryId, Audience audience, KitType kitType, Size size, String keyword)`. 정렬은 분리한다.
- `ProductQueryService.list(ProductCondition, ProductSort, PageQuery)`, `ProductQueryService.filters(ProductCondition): ProductFilters`
- `ProductFilters(List<Category> categories, List<Audience> audiences, List<KitType> kitTypes, List<Size> sizes)`
- `GET /api/products?menu=&categoryId=&audience=&kitType=&size=&q=&sort=&page=&pageSize=`
- `GET /api/products/filters?menu=&categoryId=&audience=&kitType=&size=&q=` → `ProductFiltersResponse(List<CategoryOptionResponse> categories, List<Audience> audiences, List<KitType> kitTypes, List<Size> sizes)`. 로그인하지 않아도 쓸 수 있다.

카테고리는 묶음과 `sortOrder` 순서로, 나머지는 enum을 선언한 순서로 정렬한다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `ProductBrowseTest.메뉴마다_맞는_상품만_보인다` | 메뉴 8개 각각. Clothing 상품은 Kits, Training, Retro, Accessories에 나오지 않고 대상 메뉴에는 나옴. 클리어런스가 아닌 할인 상품은 Clearance에 없음 |
| `ProductBrowseTest.카테고리를_다른_묶음으로_옮기면_메뉴에도_반영된다` | 추가한 카테고리를 Accessories에서 Training으로 이동 |
| `ProductBrowseTest.메뉴와_필터와_검색을_함께_적용한다` | 여섯 조건을 모두 적용해 상품 하나만 남음. 없는 `categoryId`는 200과 빈 목록 |
| `ProductFilterTest.판매_중인_상품에_있는_값만_준다` | 준비 중, 판매 중지 상품의 값은 없음. 품절 상품의 값은 있음. `menu=ACCESSORIES`이면 `kitTypes`와 `audiences`가 빈 목록 |
| `ProductFilterTest.자신을_뺀_나머지_조건으로_찾는다` | `menu=KITS`에서 Shirts를 골라도 Shorts와 Socks가 나옴. 이때 사이즈는 Shirts에 있는 것만 나옴 |
| `ProductFilterTest.메뉴와_검색어는_항상_적용한다` | `menu=KITS&categoryId=1`에 Training 카테고리가 없음. 검색어에 맞지 않는 상품의 값도 없음 |
| `ProductFilterTest.고른_값은_상품이_없어도_준다` | 상품이 없는 카테고리, 대상, 유니폼 종류, 사이즈를 골라도 그 값이 포함됨. 삭제된 카테고리 ID는 제외하고 200 |
| `ProductFilterTest.정해진_순서로_준다` | 등록 순서와 관계없이 묶음, 카테고리 순서, enum 순서. 값은 한 번씩만 나옴 |
| `ProductFilterTest.상품이_늘어도_쿼리_수가_같다` | 상품 2개와 20개일 때 같은 횟수. `ProductBrowseTest`의 방식을 따른다 |
| `ProductFilterTest.잘못된_조건은_입력_오류다` | `menu=NONE`, `categoryId=abc`, `audience=BABY`, 51자 검색어 → 400 `INVALID_INPUT` |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*ProductBrowseTest' --tests '*ProductFilterTest'` → FAIL
- [x] **Step 3: 구현한다.** `ProductFilterQuery`는 목록과 같은 `Specification<Product>`를 받아 `select distinct`로 값을 찾는다. 항목마다 `ProductCondition`에서 그 항목만 `null`로 바꾼 조건을 쓴다.
- [x] **Step 4:** `./gradlew build` → 성공
- [x] **Step 5: 커밋** `feat(catalog): 메뉴와 상품에 맞는 필터 조회 추가`

### Task 4: 고객 화면과 예시 상품

> 구현한 뒤 Task 5에서 메뉴, 필터, 제목, 이동 경로를 바꿨다. 아래의 화면 규칙과 테스트는 처음 계획이며, 지금 규칙은 Task 5와 설계 문서 6장을 따른다.

**Files:**
- Modify (백엔드): `seed/{LocalCatalogSeeder,SampleImage}.java`, `LocalCatalogSeederTest.java`
- Modify (생성 파일): `apps/internal/client/packages/api-client/{openapi.json,src/schema.d.ts}`
- Modify (화면): `src/lib/labels.ts`, `src/features/catalog/{product-search,products,messages}.ts`, `src/features/catalog/{product-filters,list-options-form}.tsx`, `src/components/{site-header,site-footer,breadcrumb}.tsx`, `src/app/page.tsx`, `src/app/products/page.tsx`, `src/app/products/[id]/page.tsx`
- Test: `src/features/catalog/product-search.test.ts`, `e2e/browse.spec.ts`

**Interfaces:**
- Consumes: Task 3의 두 API
- `ProductSearch`: `{ menu?, category?: number, audience?, kitType?, size?, q?, sort, page, pageSize }`. 주소의 이름도 같고, API에는 `category`를 `categoryId`로 보낸다.
- `labels.ts`: `menuLabel`, `categoryGroupLabel`, `audienceLabel`. `categoryLabel`은 지운다.
- `products.ts`: `findFilters(search: ProductSearch)`
- `ProductFilters({ search, filters })`
- `Breadcrumb`의 `links`는 `{ href?: string; label: string }[]`. `href`가 없으면 글자로 보여준다.

**예시 상품 10개 추가:** 기존 20개 뒤에 둔다. 모두 판매 중이고 재고가 있다.

| 상품 | 가격 | 사이즈 | 그림 |
|---|---|---|---|
| Training Jacket | £60.00 | S~XXL | `JACKET` |
| Training Shorts - Kids | £22.00 | 키즈 4개 | `SHORTS` |
| 1986 Retro Track Jacket | £55.00 | S~XXL | `JACKET` |
| Crest T-Shirt - Womens | £25.00 | S~XXL | `SHIRT` |
| Crest Hoodie | £50.00 | S~XXL | `HOODIE` |
| Crest Hoodie - Kids | £38.00 | 키즈 4개 | `HOODIE` |
| Crest Beanie | £15.00 | 단일 | `BEANIE` |
| Crest Backpack | £30.00 | 단일 | `BACKPACK` |
| Crest Football | £18.00 | 단일 | `BALL` |
| Crest Keyring | £5.00 | 단일 | `KEYRING` |

카테고리와 대상은 설계 문서 8장을 따른다. 새 그림 6개는 에버튼의 도안을 따라 그리지 않는다.

**화면 규칙:**
- 필터 제목은 `Category`, `Gender`, `Kit Type`, `Size`다. 항목마다 `All`을 맨 앞에 두고, 값이 없는 항목은 숨긴다.
- Kits, Training, Retro, Accessories 메뉴에서는 묶음 제목을 생략한다.
- Men, Women, Kids 메뉴에서는 `Gender`를 숨기고 주소의 `audience`를 무시한다.
- 제목은 검색 결과, `Kits > Shirts` 형식의 카테고리, 메뉴, `All Products` 순서로 고른다. 카테고리 이름은 `findFilters`의 결과에서 찾고, 없으면 다음 순서를 쓴다.
- 상품 상세의 이동 경로는 `Home / Kits / Shirts / 상품명`이다. 구분 기호는 지금의 `/`를 유지한다. 묶음은 같은 이름의 메뉴로, 카테고리는 `category`만 있는 목록으로 연결한다.
- 홈의 배너와 목록, 바닥글은 같은 이름의 메뉴로 연결한다.

- [x] **Step 1: 실패하는 테스트를 작성한다.**

| 테스트 | 확인 |
|---|---|
| `LocalCatalogSeederTest` 수정 | 30개(판매 중 28, 준비 중 1, 판매 중지 1), 이미지 30개, 사진 폴더가 있을 때 31개. 묶음 5개와 대상 3개를 모두 포함. 이름이 바뀐 카테고리가 있어도 성공. 최신순의 앞부분은 그대로 |
| `parseProductSearch` | `menu=KITS&category=1&audience=WOMEN&size=M` → 그대로 읽음. `category=KIT`, `0`, `-1`, `1.5`, `menu=FOO`, 두 번 온 값은 무시. `menu=WOMEN&audience=MEN` → `audience` 없음 |
| `toQueryString` | 모든 조건을 넣고 다시 읽으면 같음 |
| E2E `분류와_정렬로_상품을_찾는다` 수정 | Kits 메뉴 → `menu=KITS`, 제목 `Kits` → 필터에서 Shirts → 제목 `Kits > Shirts` → Socks로 바로 변경 → 첫 가격 `£15.00` |
| E2E `메뉴마다_맞는_필터를_보여준다` | Accessories: `Gender`, `Kit Type` 없음, `Mugs & Glassware` 없음, `Headwear` 있음. Women: `Gender` 없음, 묶음 제목 `Kits`와 `Clothing` 있음 |
| E2E `상품의_이동_경로로_목록에_돌아간다` | Home Replica Shirt 상세 → `Kits`, `Shirts` 링크가 각각 맞는 목록으로 이동. Crest Hoodie 상세의 `Clothing`은 링크가 아님 |
| E2E `잘못된_주소도_목록을_보여준다` 수정 | `/products?category=KIT&page=-1` → 상품이 보임. `/products?category=999999` → `No products found.` |
| E2E `한_페이지에_보여줄_개수를_고른다` 수정 | 2페이지 `13 - 24 of 28`, 24개를 고르면 `1 - 24 of 28` |
| E2E `모바일에서_가로로_넘치지_않는다` 수정 | `/products?menu=MEN`을 더하고, 필터를 펼친 상태도 확인 |

- [x] **Step 2:** `./gradlew :apps:api:test --tests '*LocalCatalogSeederTest'` → FAIL. 예시 상품을 구현하고 다시 실행 → PASS
- [x] **Step 3: 커밋** `feat(catalog): 카테고리별 예시 상품 10개 추가`
- [x] **Step 4: 실행할 DB를 준비한다.** E2E에는 새 예시 데이터가 필요하다. 개발용 DB는 그대로 두고 별도 DB를 만들어 스토어를 `local`로 실행한다(승인됨). `develop`에 병합한 뒤 다시 승인받아 개발용 DB를 비우고 새로 만든 다음 별도 DB를 지운다.
- [x] **Step 5:** `npm run api:generate` 후 `npm test`와 `npm run test:e2e` → FAIL
- [x] **Step 6: 화면을 구현한다.** 목록과 필터는 서버에서 동시에 요청한다. 필터는 지금처럼 링크로 만들어 자바스크립트 없이도 동작하게 하고, 정렬 폼은 새 조건을 모두 유지한다.
- [x] **Step 7:** `npm run lint`, `typecheck`, `test`, `build`, `test:e2e` → 모두 성공. `api:generate`를 다시 실행해도 생성 파일이 바뀌지 않는다.
- [x] **Step 8: 화면을 확인받는다.** 실제 화면을 띄워 사용자가 메뉴, 필터, 이동 경로를 PC와 모바일 폭에서 확인하고 고칠 점을 반영한다.
- [x] **Step 9: 커밋** `feat(web): 메뉴와 카테고리에 맞는 상품 필터 추가`

### Task 5: 메뉴를 필터 조합의 진입점으로 변경

Task 4의 화면을 확인하면서 사용자가 메뉴의 뜻을 바로잡아 더한 작업이다(2027-01-01 승인). 제목, 이동 경로, 카테고리와 필터의 관계도 화면을 보며 함께 정했다. 바뀐 규칙은 설계 문서 6장에 있다.

**Files:**
- Delete: `domain/Menu.java`
- Modify (백엔드): `application/ProductQueryService.java`, `web/ProductController.java`, `seed/LocalCatalogSeeder.java`(이름과 주석), `{ProductBrowseTest,ProductFilterTest,CategoryAdminTest,LocalCatalogSeederTest}.java`
- Create (화면): `src/features/catalog/{menus,menus.test}.ts`
- Modify (화면): Task 4의 화면 파일과 테스트(`breadcrumb.tsx`는 Task 4 이전으로 되돌림), `packages/api-client`의 생성 파일

**Interfaces:**
- `ProductCondition(CategoryGroup group, Long categoryId, Audience audience, boolean clearance, KitType kitType, Size size, String keyword)`
- `GET /api/products`, `GET /api/products/filters`: `menu` 대신 `group`, `clearance`. `clearance`는 `true`일 때만 조건으로 쓴다.
- `ProductFiltersResponse`에 `boolean clearance` 추가. 클리어런스 상품이 있거나 이미 골랐으면 `true`
- 카테고리의 값은 검색어만으로 찾는다. 나머지 항목의 값은 자신을 뺀 모든 조건으로 찾는다.
- `menus.ts`의 `MENUS`: 메뉴마다 이름과 `ProductSearch`의 조건. `labels.ts`의 `menuLabel`은 지운다.
- `ProductSearch`: `menu` 대신 `group`, `clearance`. `group`과 `category`가 모두 있으면 `category`만 쓴다.

- [x] **Step 1:** 백엔드 테스트를 새 조건으로 바꾸고 실패를 확인한 뒤 구현한다.
- [x] **Step 2:** `npm run api:generate` 후 화면 테스트를 바꾸고 실패를 확인한 뒤 구현한다.
- [x] **Step 3:** 리뷰 지적 가운데 남은 것을 반영한다. 빈 필터 숨김, 링크 이름의 묶음, 카테고리 삭제와 상품 변경이 겹치는 테스트
- [x] **Step 4:** 백엔드와 화면의 전체 검사 → 모두 성공
- [x] **Step 5:** 화면을 사용자에게 확인받고 커밋한다.

### 마무리

- [x] 브랜치 전체를 리뷰받고, 지적 사항을 확인해 반영한다. 리뷰 범위는 Task 4까지다.
- [x] `docs/progress.md`에서 카테고리 구조 개편을 완료로 바꾸고 다음 할 일을 1-5 ②로 바꾼다. 이 계획의 상태와 설계 문서에서 달라진 내용도 고친다.
- [x] 병합 커밋 `merge: 카테고리 구조 개편`을 승인받아 `develop`에 `--no-ff`로 병합하고 브랜치를 삭제한다.
