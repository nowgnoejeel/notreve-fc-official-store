# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1과 이름 정리 완료, 1-2 완료, 1-3 완료, 1-4 완료, 1-5 ① 완료, 카테고리 구조 개편 완료, 1-5 ② 완료
- 브랜치: `develop`. 지표, 전체 실행 Compose, 예시 주문, CI 변경을 모두 병합했다.
- 갱신일: 2027-01-02

## 다음 할 일

1. 1-5 ③을 `docs/superpowers/plans/2027-01-01-phase1-5c-run-metrics-docs.md`의 Task 5(기술 결정 기록)부터 `develop`에서 직접 한다. Task 1~4는 병합했다. 시작하기 전에 `develop`의 CI 네 작업이 통과했는지 확인한다. 계획은 승인됐고 커밋과 병합만 매번 승인받는다. 전체 실행은 계획의 "검사 환경"처럼 다른 포트와 프로젝트 이름으로 확인한다. 사이트 캡처(`docs/ui-references/`)는 사용자가 지웠다. 사용자의 DB를 건드리지 않고 화면을 검사하는 스크립트는 `.superpowers/sdd/2027-01-01-phase1-5b-admin-web/`(Git에 없음)의 `isolated.sh`와 `check.sh`이며, 쓰는 법은 같은 폴더의 `progress.md`에 있다.

## 로컬 실행

스토어 전체를 컨테이너로 실행한다. 아래 개발용 서버와 포트가 겹치므로 둘 중 하나만 켠다. 데이터는 개발용과 따로 저장한다.

```bash
docker compose up --build
```

개발할 때는 MySQL과 Mailpit만 컨테이너로 실행한다.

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

로고, 배너, 배지는 저장소의 `public/brand/`에 있다. 상품 사진은 아직 Git에서 제외한다. `docs/product-image/`에 있으면 예시 상품을 만들 때 자동으로 쓰고, 마킹 미리보기의 유니폼 뒷면은 저장소의 루트에서 한 번만 복사한다. 없으면 대체 그림이 나온다.

```bash
L=apps/internal/client/apps/web/public/local && mkdir -p $L
for k in home away third goalkeeper; do cp docs/product-image/$k-shirt/$k-shirt-back-for-number.png $L/back-$k.png; done
```

- 고객 화면: http://localhost:3000
- 상품 목록: http://localhost:8080/api/products (처음 실행하면 예시 상품이 만들어진다)
- 받은 메일: http://localhost:8025
- API 문서: http://localhost:8080/swagger-ui.html
- 지표: http://localhost:8081/actuator/prometheus, 상태: http://localhost:8081/actuator/health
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
- [x] 카테고리 구조 개편
- [x] 1-5 ② 관리자 화면
- [ ] 1-5 ③ 전체 실행 Compose, 요청·외부 호출 지표, README, 기술 결정 기록

## 로드맵

- [ ] 1단계 판매 핵심: 설계 승인됨 (2026-12-30)
- [ ] 2단계 판매 후 업무
- [ ] 3단계 판매 확장
- [ ] 4단계 발매 트래픽
