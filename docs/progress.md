# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1과 이름 정리 완료, 1-2 완료, 1-3 완료, 1-4 완료
- 브랜치: `develop`
- 갱신일: 2026-12-31

## 다음 할 일

1. 1-5 ① 고객 화면을 Task 3(프론트엔드 기반과 상품 둘러보기)부터 이어서 구현한다. Task 1(API 문서 타입 정리)과 Task 2(백엔드 문구를 영어로 변경)는 완료. 로컬 DB에는 예전 한국어 예시 상품이 남아 있어 Task 3에서 DB를 새로 만들어야 하며, 실행하기 전에 사용자에게 묻는다. 계획: `docs/superpowers/plans/2026-12-31-phase1-5a-customer-web.md` (승인됨 2026-12-31)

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
- [ ] 1-5 ① 고객 화면
- [ ] 1-5 ② 관리자 화면
- [ ] 1-5 ③ 전체 실행 Compose, 요청·외부 호출 지표, README, 기술 결정 기록

## 로드맵

- [ ] 1단계 판매 핵심: 설계 승인됨 (2026-12-30)
- [ ] 2단계 판매 후 업무
- [ ] 3단계 판매 확장
- [ ] 4단계 발매 트래픽
