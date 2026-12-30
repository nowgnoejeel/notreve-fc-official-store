# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1과 이름 정리 완료, 1-2 진행 중 (7개 작업 중 Task 1 재고, Task 2 상품, Task 3 선수 명단, Task 4 배지, Task 5 이미지, Task 6 고객용 조회 완료)
- 브랜치: `develop`
- 갱신일: 2026-12-30

## 다음 할 일

1. 1-2 구현 계획의 Task 7 예시 상품을 `feature/catalog-seed`에서 구현한다. 계획: `docs/superpowers/plans/2026-12-30-phase1-2-catalog-inventory.md`

## 로컬 실행

```bash
docker compose -f infra/docker/compose.yaml up -d --wait
cd apps/internal/service
./gradlew build
./gradlew :apps:api:bootRun --args='--spring.profiles.active=local'
```

- API 문서: http://localhost:8080/swagger-ui.html
- 예시 계정: `admin@notrevefc.local`(관리자), `fan@notrevefc.local`(고객). 비밀번호는 둘 다 `password1!`

## 승인 대기

- (1-3 설계 때) 영국이 아닌 배송지로 주문하면 어떻게 할지. 배송지는 전 세계 주소를 받지만, 1단계 배송은 영국 내 일반 배송뿐이고 해외 배송은 3단계에 있다.

## 1단계 분할 (승인됨)

계획 → 승인 → 구현을 하나씩 진행한다. 관리자 API는 각 기능과 함께 만든다.

- [x] 1-1 프로젝트 기반, CI, 회원·로그인
- [ ] 1-2 카탈로그, 마킹, 재고
- [ ] 1-3 장바구니, 주문, 재고 선점·만료
- [ ] 1-4 가짜 결제 서버, 결제, 취소·환불, 배송 상태, 이메일
- [ ] 1-5 Next.js 고객·관리자 화면, README

## 로드맵

- [ ] 1단계 판매 핵심: 설계 승인됨 (2026-12-30)
- [ ] 2단계 판매 후 업무
- [ ] 3단계 판매 확장
- [ ] 4단계 발매 트래픽
