# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**. 구현과 릴리스 전 리뷰를 마쳤고 `v0.1.0`을 내기 전이다.
- 브랜치: `develop`. 진행 중인 기능 브랜치는 없다.
- 갱신일: 2027-01-02

## 다음 할 일

1. Docker 파일을 용도별로 나눈다(사용자 결정: 루트의 `compose.yaml`도 옮기고 더미 데이터보다 먼저 한다). `infra/docker/`를 `common/`(MySQL, Mailpit의 공통 설정), `dev/`(개발용), `prod/`(전체 실행, 예시 주문)로 나누고 두 Compose가 `extends`로 공통 설정을 가져온다. `prod`라는 이름은 사용자가 정했다. 제안: Dockerfile과 `.dockerignore`는 각 앱의 루트(`apps/external/payment-gateway`, `apps/internal/service`, `apps/internal/client`)로 옮기고, 상품 사진은 이미지에 넣지 않고 Compose에서 읽기 전용으로 연결한다.
2. 더미 데이터는 사용자가 준비하고 있다. 받으면 넣는 방법을 정해 승인받고, README의 화면 캡처(`docs/images/`)를 다시 찍는다.
3. `docs/superpowers/plans/2027-01-01-phase1-5c-run-metrics-docs.md`의 Step 5: `release/0.1.0`을 만들어 `main`에 병합하고 `v0.1.0` 태그를 붙일지, 공개 서버에 배포할지(백로그) 사용자에게 묻는다. 1단계 완료 기준은 모두 충족했다.

사용자의 DB를 건드리지 않고 화면을 검사하는 스크립트는 `.superpowers/sdd/2027-01-01-phase1-5b-admin-web/`(Git에 없음)의 `isolated.sh`와 `check.sh`이며, 쓰는 법은 같은 폴더의 `progress.md`에 있다. 전체 실행은 `docs/superpowers/plans/2027-01-01-phase1-5c-run-metrics-docs.md`의 "검사 환경"처럼 다른 포트와 프로젝트 이름으로 확인한다.

## 로컬 실행

전체 실행, 개발용 실행, 주소, 예시 계정은 [README](../README.md)에 있다. 여기에는 README에 없는 것만 적는다.

- 소스를 바꾼 뒤 전체를 실행할 때는 `docker compose up --build`로 이미지를 다시 만든다.
- 스토어의 API가 바뀌면 스토어를 켜고 `apps/internal/client`에서 `npm run api:generate`로 타입을 다시 만든다.
- E2E는 같은 폴더에서 `npm run test:e2e`로 실행한다. 스토어와 결제 서버가 켜져 있어야 하고, 화면이 꺼져 있으면 먼저 `npm run build`를 한다.

로고, 배너, 배지는 저장소의 `public/brand/`에 있다. 상품 사진은 아직 Git에서 제외한다. `docs/product-image/`에 있으면 예시 상품을 만들 때 자동으로 쓰고, 마킹 미리보기의 유니폼 뒷면은 저장소의 루트에서 한 번만 복사한다. 없으면 대체 그림이 나온다.

```bash
L=apps/internal/client/apps/web/public/local && mkdir -p $L
for k in home away third goalkeeper; do cp docs/product-image/$k-shirt/$k-shirt-back-for-number.png $L/back-$k.png; done
```

## 승인 대기

- 위 Docker 폴더 구성
- `v0.1.0`을 낼지, 공개 서버에 배포할지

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
- [x] 1-5 ③ 전체 실행 Compose, 요청·외부 호출 지표, README, 기술 결정 기록

## 로드맵

- [ ] 1단계 판매 핵심: 구현 완료, `v0.1.0` 릴리스 전
- [ ] 2단계 판매 후 업무
- [ ] 3단계 판매 확장
- [ ] 4단계 발매 트래픽
