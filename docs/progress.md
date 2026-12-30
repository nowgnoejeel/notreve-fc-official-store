# 진행 상황

세션이 초기화돼도 이어서 작업하기 위한 문서다. 현재 상태만 적고, 지난 내용은 Git 이력에 맡긴다.

## 현재 위치

- 로드맵: **1단계 판매 핵심**, 1-1 완료, 이름 정리 후 1-2 설계 시작
- 브랜치: `develop`. 이름 정리에 쓸 브랜치 이름은 시작할 때 승인받는다
- 갱신일: 2026-12-30

## 다음 할 일

1. 1-2를 시작하기 전에 이름의 `notreve`를 `notrevefc`로 통일한다. 기능 변경 없이 이름만 바꾸고, 1-1 구현 계획에 적힌 이름도 함께 고친다.
   - 루트 패키지: `com.notreve.store` → `com.notrevefc.store`
   - `apps/internal/service/settings.gradle`의 `rootProject.name`: `notreve-store` → `service`
   - `application.yaml`의 `spring.application.name`: `notreve-store` → `api`
   - Gradle 플러그인 ID와 파일 이름: `notreve.java-conventions` → `notrevefc.java-conventions`
   - 예시 계정의 이메일: `@notreve.local` → `@notrevefc.local`. 아래 로컬 실행의 계정도 고친다.
   - 그대로 둔다: 구단 이름 `Notreve FC`, 레포와 Docker Compose의 이름 `notreve-fc-official-store`
   - 로컬 DB에는 이전 이메일의 예시 계정과, 이전 `LoginMember` 클래스 이름이 저장돼 읽을 수 없는 로그인 세션이 남는다. 정리하는 방법을 시작할 때 함께 승인받는다.
2. 1-2 카탈로그, 마킹, 재고의 구현 계획을 쓰고 승인받는다. 설계 문서의 1단계 내용을 바탕으로 한다.

## 로컬 실행

```bash
docker compose -f infra/docker/compose.yaml up -d --wait
cd apps/internal/service
./gradlew build
./gradlew :apps:api:bootRun --args='--spring.profiles.active=local'
```

- API 문서: http://localhost:8080/swagger-ui.html
- 예시 계정: `admin@notreve.local`(관리자), `fan@notreve.local`(고객). 비밀번호는 둘 다 `password1!`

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
