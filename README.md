# Delivery

배달 주문·결제 서비스. 손님은 주문·결제하고, 사장님은 주문을 접수·관리하고, 운영자는 전체 주문·결제를 조회한다.

## 구성

```
Next.js(화면) ──REST──▶ Spring Boot(로직·DB) ──▶ PostgreSQL
```

| 구분       | 스택                                                             |
| ---------- | ---------------------------------------------------------------- |
| 백엔드     | Java 21, Spring Boot 4.2, JPA + MyBatis, Spring Security, Flyway |
| 프론트엔드 | Next.js 16 (App Router), TypeScript, Tailwind CSS                |
| DB         | PostgreSQL 17 (로컬은 Docker)                                    |
| 결제       | 토스페이먼츠 (테스트 키)                                         |

## 문서

| 위치                                         | 내용                                         |
| -------------------------------------------- | -------------------------------------------- |
| [docs/project-plan.md](docs/project-plan.md) | 기획서 (범위·테이블·상태·결제 흐름)          |
| [docs/adr/](docs/adr/)                       | 설계 결정 기록 (배경 → 선택지 → 결정 → 이유) |
| [docs/api/](docs/api/)                       | API 명세                                     |
| [docs/db/](docs/db/)                         | 테이블 정의                                  |
| [docs/design/](docs/design/)                 | 화면 목록·디자인 시스템                      |

## 개발 방식과 AI 활용

- 설계 결정은 직접 내리고 ADR(`docs/adr/`)로 남겼다.
- AI(Claude Code)는 규칙과 훅으로 제약한 상태에서 구현 보조로 썼다.
    - `CLAUDE.md`, `.claude/rules/`: 네이밍·구조·결제 안전 규칙
    - `.claude/hooks/`: 이미 적용된 DB 마이그레이션 수정 차단, AI 서명 커밋 차단
    - `.claude/settings.json`: 시크릿 파일(`.env`) 읽기 금지
- 작업마다 계획서(`.notes/`)를 먼저 쓰고, 변경은 PR 단위로 리뷰한 뒤 Squash merge했다.
