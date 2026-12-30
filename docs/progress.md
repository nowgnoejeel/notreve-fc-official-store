# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1과 이름 정리 완료, 1-2 완료, 1-3 진행 중(Task 1 완료)
- 브랜치: `develop`. `feature/player-number-swap`이 남아 있으면 Task 1의 커밋이나 병합을 승인받는 중이다.
- 갱신일: 2026-12-30

## 다음 할 일

1. `feature/badge-without-season`에서 배지의 `season`을 없앤다(승인됨). 유니폼에만 연결, 연결된 배지 삭제 금지, 배지가 연결된 상품을 유니폼 분류에서 빼기 금지는 유지한다.
2. `docs/superpowers/plans/2026-12-30-phase1-3-cart-order.md`의 Task 2부터 직접 구현한다(`superpowers:executing-plans`).

## 로컬 실행

```bash
docker compose -f infra/docker/compose.yaml up -d --wait
cd apps/internal/service
./gradlew build
./gradlew :apps:api:bootRun --args='--spring.profiles.active=local'
```

- 상품 목록: http://localhost:8080/api/products (처음 실행하면 예시 상품이 만들어진다)
- API 문서: http://localhost:8080/swagger-ui.html
- 예시 계정: `admin@notrevefc.local`(관리자), `fan@notrevefc.local`(고객). 비밀번호는 둘 다 `password1!`

## 승인 대기

없음

## 1단계 분할 (승인됨)

계획 → 승인 → 구현을 하나씩 진행한다. 관리자 API는 각 기능과 함께 만든다.

- [x] 1-1 프로젝트 기반, CI, 회원·로그인
- [x] 1-2 카탈로그, 마킹, 재고
- [ ] 1-3 장바구니, 주문, 재고 선점·만료
- [ ] 1-4 가짜 결제 서버, 결제, 취소·환불, 배송 상태, 이메일
- [ ] 1-5 Next.js 고객·관리자 화면, README

## 로드맵

- [ ] 1단계 판매 핵심: 설계 승인됨 (2026-12-30)
- [ ] 2단계 판매 후 업무
- [ ] 3단계 판매 확장
- [ ] 4단계 발매 트래픽
