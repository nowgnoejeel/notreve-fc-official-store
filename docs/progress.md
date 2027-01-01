# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1과 이름 정리 완료, 1-2 완료, 1-3 완료, 1-4 완료, 1-5 ① 완료
- 브랜치: `feature/category`
- 갱신일: 2027-01-01

## 다음 할 일

1. 카테고리 구조 개편을 `feature/category` 브랜치에서 구현한다. Task 1(카테고리 관리 API), Task 2(상품을 새 카테고리로 전환), Task 3(메뉴와 필터 조회)을 마쳤고, 다음은 Task 4(고객 화면과 예시 상품)다. 예시 상품은 더했고 고객 화면이 남았다. 화면을 마칠 때까지 메뉴 필터와 상품 상세는 제대로 동작하지 않는다. 이 브랜치의 스토어를 실행하면 개발용 DB가 새 구조로 바뀌어 `develop`의 스토어를 실행할 수 없으므로, 병합할 때까지 별도 DB로만 실행한다(승인됨). 실행 방법은 아래 "별도 DB로 실행"에 있다. 병합한 뒤에는 다시 승인받아 개발용 DB를 비우고 새로 만든 다음 별도 DB를 지운다. 계획은 승인됨(2027-01-01): `docs/superpowers/plans/2027-01-01-category-restructure.md`. 관리자의 상품 등록 화면이 카테고리를 쓰므로 1-5 ②보다 먼저 한다.
2. 1-5 ② 관리자 화면을 계획한다.

## 로컬 실행

```bash
docker compose -f infra/docker/compose.yaml up -d --wait
cd apps/internal/service
./gradlew build
./gradlew :apps:api:bootRun --args='--spring.profiles.active=local'
```

가짜 결제 서버는 따로 실행한다. 꺼져 있으면 결제한 주문이 결제 확인 중으로 남는다.

```bash
cd apps/external/payment-gateway
./gradlew bootRun
```

별도 DB로 실행: `feature/category`를 병합하면 이 항목과 컨테이너 `notreve-store-category-mysql`, 이미지 폴더 `apps/internal/service/apps/api/.local/images-category`를 지운다.

```bash
docker compose -f infra/docker/compose.yaml up -d --wait mailpit
docker start notreve-store-category-mysql   # 3307 포트
cd apps/internal/service
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3307/store STORE_IMAGES_DIRECTORY=./.local/images-category \
  ./gradlew :apps:api:bootRun --args='--spring.profiles.active=local'
```

고객 화면은 Node.js 26으로 실행한다. 스토어의 API가 바뀌면 `npm run api:generate`로 타입을 다시 만든다.

```bash
cd apps/internal/client
npm ci
npm run dev        # 테스트할 때는 npm run build 후 npm run test:e2e
```

Git에서 제외한 원본 이미지가 있으면 로고와 배너로 쓴다. 저장소의 루트에서 한 번만 복사한다. 로고 옆 문구(`wordmark.png`)와 배지 로고는 사용자가 고친 그림을 쓴다. 상품 사진은 `docs/product-image/`에 있으면 예시 상품을 만들 때 자동으로 쓴다.

```bash
L=apps/internal/client/apps/web/public/local && mkdir -p $L
cp docs/ui-references/{emblem,wordmark,banner-1,banner-3,banner-4,banner-5}.png $L/
cp docs/ui-references/badge-premier-league-player.png $L/badge-reimerp-league-player.png
cp docs/ui-references/badge-no-room-for-racism.png $L/
for k in home away third goalkeeper; do cp docs/product-image/$k-shirt/$k-shirt-back-for-number.png $L/back-$k.png; done
```

- 고객 화면: http://localhost:3000
- 상품 목록: http://localhost:8080/api/products (처음 실행하면 예시 상품이 만들어진다)
- 받은 메일: http://localhost:8025
- API 문서: http://localhost:8080/swagger-ui.html
- 예시 계정: `admin@notrevefc.local`(관리자), `fan@notrevefc.local`(고객). 비밀번호는 둘 다 `password1!`

## 승인 대기

없음

## 1단계 분할 (승인됨)

계획 → 승인 → 구현을 하나씩 진행한다. 관리자 API는 각 기능과 함께 만든다.

- [x] 1-1 프로젝트 기반, CI, 회원·로그인
- [x] 1-2 카탈로그, 마킹, 재고
- [x] 1-3 장바구니, 주문, 재고 선점·만료
- [x] 1-4 ① 가짜 결제 서버, 결제, 환불, 결과 조회
- [x] 1-4 ② 주문 취소, 배송 상태, 이메일
- [x] 1-5 ① 고객 화면
- [ ] 카테고리 구조 개편
- [ ] 1-5 ② 관리자 화면
- [ ] 1-5 ③ 전체 실행 Compose, 요청·외부 호출 지표, README, 기술 결정 기록

## 로드맵

- [ ] 1단계 판매 핵심: 설계 승인됨 (2026-12-30)
- [ ] 2단계 판매 후 업무
- [ ] 3단계 판매 확장
- [ ] 4단계 발매 트래픽
