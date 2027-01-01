# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1과 이름 정리 완료, 1-2 완료, 1-3 완료, 1-4 완료, 1-5 ① 완료, 카테고리 구조 개편 완료, 1-5 ② 완료
- 브랜치: `develop`. 1-5 ③에 앞서 로고, 배너, 배지의 수정한 이미지를 저장소에 추가했다.
- 갱신일: 2027-01-01

## 다음 할 일

1. 1-5 ③ 전체 실행 Compose, 요청·외부 호출 지표, README, 기술 결정 기록의 구현 계획을 쓰고 승인받는다. 시작하기 전에 `docs/backlog.md`에서 이때 처리할 항목(로컬 이미지 폴더의 위치)을 이번 작업에 포함할지 승인받는다. 사용자의 DB를 건드리지 않고 화면을 검사하는 스크립트는 `.superpowers/sdd/2027-01-01-phase1-5b-admin-web/`(Git에 없음)의 `isolated.sh`와 `check.sh`이며, 쓰는 법은 같은 폴더의 `progress.md`에 있다.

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

로고, 배너, 배지는 저장소의 `public/brand/`에 있다. 상품 사진은 아직 Git에서 제외한다. `docs/product-image/`에 있으면 예시 상품을 만들 때 자동으로 쓰고, 마킹 미리보기의 유니폼 뒷면은 저장소의 루트에서 한 번만 복사한다. 없으면 대체 그림이 나온다.

```bash
L=apps/internal/client/apps/web/public/local && mkdir -p $L
for k in home away third goalkeeper; do cp docs/product-image/$k-shirt/$k-shirt-back-for-number.png $L/back-$k.png; done
```

- 고객 화면: http://localhost:3000
- 상품 목록: http://localhost:8080/api/products (처음 실행하면 예시 상품이 만들어진다)
- 받은 메일: http://localhost:8025
- API 문서: http://localhost:8080/swagger-ui.html
- 예시 계정: `admin@notrevefc.local`(관리자), `fan@notrevefc.local`(고객). 비밀번호는 둘 다 `password1!`

## 승인 대기

1-5 ③의 설계 방향. 아래는 모두 추천안이며 아직 결정되지 않았다. 승인받으면 짧은 설계 문서를 쓰고 구현 계획으로 넘어간다.

- 전체 실행: 저장소 루트에 `compose.yaml`을 새로 두고, 개발용 `infra/docker/compose.yaml`과 DB·이미지 볼륨을 나눈다. 같은 DB를 쓰면 이미지 폴더가 달라 상품 사진이 깨진다.
- 이미지: 상품 사진을 커밋하기 전까지 다른 컴퓨터의 Compose 실행에는 대체 그림이 나온다. 사용자는 어디서 실행해도 같은 데이터가 채워지기를 원하므로, 첫 실행 때 전용 볼륨에 예시 데이터를 채우는 방식을 추천했다.
- 예시 주문: 지금은 만들지 않아 첫 실행 때 관리자 주문 화면이 비어 있다. 넣을지 묻는다.
- 백로그의 "로컬 이미지 폴더 위치"를 이번 작업에 포함할지
- 지표: 별도 관리 포트의 Prometheus 형식. 결제 호출은 자동 지표, 메일 발송은 직접 잰다.
- CI의 E2E를 전체 실행 Compose로 돌리기
- 한국어 README와 `docs/decisions/`의 기술 결정 기록 6개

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
