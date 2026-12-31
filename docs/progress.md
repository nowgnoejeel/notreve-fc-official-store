# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1과 이름 정리 완료, 1-2 완료, 1-3 완료, 1-4 완료, 1-5 ① 완료
- 브랜치: `develop`
- 갱신일: 2026-12-31

## 다음 할 일

1. 카테고리 구조 개편을 브레인스토밍부터 시작한다(사용자 결정 2026-12-31). 설계를 승인받은 뒤 별도 브랜치에서 구현한다. 관리자의 상품 등록 화면이 카테고리를 쓰므로 1-5 ②보다 먼저 한다.
   - 방향: 지금 enum인 카테고리를 도메인으로 만들어 축구 용품에 맞게 구조화하고, 고객 화면의 필터도 카테고리에 맞게 바뀌게 한다.
   - 정할 것: 상품 종류, 대상(남성, 여성, 키즈), 판매 구분(레트로, 클리어런스)이 섞인 값의 분리, `Category.KIT`에 묶인 시즌·유니폼 종류·마킹·배지 규칙의 기준, 계층과 관리자의 관리 범위, 카테고리별 필터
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
