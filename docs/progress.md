# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1 Task 5까지 완료, Task 6 시작 전
- 브랜치: `develop`. 다음 작업은 `feature/local-dev`에서 한다
- 갱신일: 2026-12-30

## 다음 할 일

1. `feature/local-dev`에서 1-1 구현 계획의 Task 6을 구현한다: `docs/superpowers/plans/2026-12-30-phase1-1-foundation-member.md`
   - `superpowers:executing-plans`와 `superpowers:test-driven-development` 스킬을 쓰고, `CLAUDE.md` 규칙과 다르면 `CLAUDE.md`를 따른다.
   - 함께 고치기로 승인됨: `/addresses/abc`처럼 ID가 숫자가 아닌 요청의 400 응답에 `code`가 빠지는지 테스트로 확인하고, `ApiExceptionHandler`에서 `INVALID_INPUT`으로 응답하게 한다.

## 로컬 실행

```bash
docker compose -f infra/docker/compose.yaml up -d --wait
cd apps/internal/service
./gradlew build
./gradlew :apps:api:bootRun --args='--spring.profiles.active=local'
```

## 승인 대기

- (1-3 설계 때) 영국이 아닌 배송지로 주문하면 어떻게 할지. 배송지는 전 세계 주소를 받지만, 1단계 배송은 영국 내 일반 배송뿐이고 해외 배송은 3단계에 있다.

## 1단계 분할 (승인됨)

계획 → 승인 → 구현을 하나씩 진행한다. 관리자 API는 각 기능과 함께 만든다.

- [ ] 1-1 프로젝트 기반, CI, 회원·로그인
- [ ] 1-2 카탈로그, 마킹, 재고
- [ ] 1-3 장바구니, 주문, 재고 선점·만료
- [ ] 1-4 가짜 결제 서버, 결제, 취소·환불, 배송 상태, 이메일
- [ ] 1-5 Next.js 고객·관리자 화면, README

## 로드맵

- [ ] 1단계 판매 핵심: 설계 승인됨 (2026-12-30)
- [ ] 2단계 판매 후 업무
- [ ] 3단계 판매 확장
- [ ] 4단계 발매 트래픽
