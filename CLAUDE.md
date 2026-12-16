# 배달 주문·결제 프로젝트

> 항상 읽히는 공통 규칙만 여기에 둔다. 영역별 규칙은 `.claude/rules/`에 있고, 해당 경로의 파일을 작업할 때 자동으로 함께 읽힌다.

## 1. 개요

- 기획서: [docs/project-plan.md](docs/project-plan.md) — 범위·테이블·상태·결제 흐름은 기획서를 기준으로 한다.
- 3티어 구조: `Next.js(화면) ──REST──▶ Spring Boot(로직·DB) ──▶ PostgreSQL`, 결제는 토스페이먼츠 테스트 키 사용
- 사용자 역할 3종: `CUSTOMER`(손님), `OWNER`(사장님), `ADMIN`(운영자)

## 2. 기술 스택과 폴더 구조

| 구분       | 스택                                                                                                        |
| ---------- | ----------------------------------------------------------------------------------------------------------- |
| 백엔드     | Java 21, Spring Boot 4.2, JPA + MyBatis, Spring Security, Flyway(DB 변경을 버전별 SQL 파일로 관리하는 도구) |
| 프론트엔드 | Next.js App Router(폴더 구조가 곧 URL이 되는 라우팅 방식), TypeScript, Tailwind CSS                         |
| DB         | PostgreSQL 17 (로컬은 Docker 컨테이너 `delivery-postgres-17`)                                               |

```
delivery/
├── backend/     # Spring Boot
├── frontend/    # Next.js
│   └── CLAUDE.md # Next.js가 만드는 AGENTS.md를 불러옴 (@AGENTS.md)
├── docs/
│   ├── project-plan.md   # 기획서
│   ├── adr/              # 설계 결정 기록
│   ├── db/               # 테이블 정의, ERD
│   ├── api/              # API 명세
│   └── design/           # 화면 목록, 디자인 시스템
├── .notes/      # 작업용 계획서·체크리스트
├── .claude/
│   ├── rules/   # 영역별 규칙
│   └── hooks/   # 규칙 강제 스크립트
├── docker-compose.yml   # 로컬 개발용 PostgreSQL
└── CLAUDE.md
```

### 문서 규칙

- 설계 결정을 새로 하거나 바꾸면 `docs/adr/`에 ADR(배경 → 선택지 → 결정 → 이유를 남기는 결정 기록)을 추가한다. 파일 이름: `NNNN-제목.md`
- 기존 ADR을 뒤집을 때는 원래 파일을 고치지 않고, 새 ADR을 만들어 원래 ADR의 상태를 "대체됨 (→ NNNN)"으로 바꾼다.
- 구현 전 계획서는 `.notes/YYYY-MM-DD-작업명.md`에 남긴다. 오래 유지할 내용은 `docs/`로 옮긴다.
- `docs/db/`, `docs/api/`, `docs/design/`은 내용이 생길 때 만든다.

### 영역별 규칙 파일

| 파일                        | 읽히는 시점                            | 내용                                                                        |
| --------------------------- | -------------------------------------- | --------------------------------------------------------------------------- |
| `.claude/rules/backend.md`  | `backend/**` 작업 시                   | Java 네이밍·컨트롤러·Vo 이름, 패키지 구조, JPA+MyBatis, Entity, API, 테스트 |
| `.claude/rules/frontend.md` | `frontend/**` 작업 시                  | React 네이밍, 컴포넌트·라우트 구조, 금액 표시, 디자인 토큰                  |
| `.claude/rules/db.md`       | 마이그레이션·Mapper XML·Entity 작업 시 | 테이블·제약조건 이름, Flyway, `COMMENT ON` 필수, 금액 타입                  |

## 3. 공통 코딩 규칙

- **들여쓰기**: 모든 언어 스페이스 4칸

### 공통화 (중복 금지)

- 프론트·백엔드 모두, **2곳 이상에서 쓰는 함수·UI·스타일은 공용 위치에 한 번만 만들고 참조해서 쓴다.** 같은 코드를 페이지·클래스마다 복사해 두지 않는다.
- 새로 만들기 전에 공용 위치에 비슷한 것이 있는지 먼저 찾는다.
- 처음엔 한 곳에서만 쓰다가 **두 번째 사용처가 생기면**, 그 작업 안에서 공용으로 옮기고 **기존 사용처의 코드도 지우고 공용 함수 참조로 바꾼다.** 나중으로 미루지 않는다.
- 공용 위치: 백엔드는 `.claude/rules/backend.md`, 프론트는 `.claude/rules/frontend.md`의 "공통화" 항목 참고

### 주석

- 주석에는 **역할만** 적는다. "이 방식이 더 깔끔하다", "좋은 구조" 같은 주관적 의견은 쓰지 않는다.
- 클래스·핵심 메서드에는 역할을 1~2줄로 적는다. 파라미터·반환값은 이름만으로 뜻이 분명하지 않을 때만 짧게 적는다.
- 코드 안 주석은 코드만 봐서는 알기 어려운 **비즈니스 규칙**이 있을 때만 단다. 코드를 그대로 풀어 쓰지 않는다.
- 기존 주석은 함부로 지우지 않는다. 틀린 내용이면 고친다.

```java
// ⭕ 역할만 간결하게
/**
 * 주문을 수락한다. PAID 상태에서만 가능하다.
 */
public void accept() { ... }

/**
 * 가게 거절 시 결제를 전액 취소한다.
 * @param reason 거절 사유 (토스 취소 요청에 그대로 전달)
 */
public void refundOnReject(String reason) { ... }

// ❌ 주관적 의견, 코드 반복, 장황한 설명
/**
 * 주문을 수락하는 메서드입니다. 상태 패턴을 쓰는 것보다 이 방식이 훨씬 깔끔하고
 * 유지보수에 좋습니다. 먼저 상태를 확인하고, 그다음 상태를 ACCEPTED로 바꿉니다.
 * @param 없음
 * @return 없음
 */
```

## 4. 결제 안전 규칙 (반드시 지킬 것)

> 백엔드·프론트 양쪽에 걸리는 핵심 규칙이라 항상 읽히는 이 파일에 둔다.

| 규칙                                                                                             | 이유                                                  |
| ------------------------------------------------------------------------------------------------ | ----------------------------------------------------- |
| 금액은 **서버에서만** 계산한다. 브라우저가 보낸 금액은 저장된 주문 금액과 비교하는 용도로만 쓴다 | 브라우저 값은 조작될 수 있음                          |
| 토스 API 호출은 **DB 트랜잭션 밖**에서 한다 (트랜잭션 ① 검증 → API 호출 → 트랜잭션 ② 저장)       | 외부 API가 느리면 DB 연결을 오래 붙잡아 전체가 느려짐 |
| 결제 승인·취소 요청에는 멱등 키(같은 요청을 여러 번 보내도 한 번만 처리되게 하는 키)를 붙인다    | 재시도·중복 클릭으로 인한 이중 결제 방지              |
| 승인 성공 후 DB 저장이 실패하면 결제 취소 또는 재확인 대상으로 남긴다                            | 돈은 나갔는데 주문이 없는 상태 방지                   |
| 웹훅은 받은 내용을 그대로 믿지 않고 토스 결제 조회 API로 다시 확인한다                           | 위조 요청 방지                                        |
| 시크릿 키는 환경 변수로만 읽는다. 코드·설정 파일·Git에 넣지 않는다                               | 키 유출 방지                                          |
| 시크릿 키, 카드 정보, `paymentKey` 전체 값은 로그에 남기지 않는다                                | 로그를 통한 정보 유출 방지                            |

## 5. Git 규칙 (중요)

### 브랜치 — GitHub Flow (ADR 0011)

- 작업마다 `main`에서 브랜치를 만든다: `타입/짧은-설명` — `feat/order-api`, `fix/payment-duplicate`, `docs/adr-0013`, `chore/setup`
- `main`에는 **PR로만** 합친다. `main`에 직접 커밋·push하지 않는다.
- 합치는 방식은 **Squash merge**. PR 제목이 커밋 메시지가 되므로 아래 커밋 형식을 따른다. 합친 브랜치는 지운다.
- PR 본문: 무엇을 왜 바꿨는지, 확인 방법(실행한 테스트). AI·도구 서명은 넣지 않는다.
- 배포: `main` 병합 → dev·stg, `v*` 태그 → prod.

### 커밋

- 커밋 메시지에는 **변경 내용 요약만** 적는다.
- **`Co-Authored-By: Claude`, `Generated with Claude Code` 등 AI·도구 서명이나 트레일러를 넣지 않는다.**
- 커밋 작성자(author)는 저장소의 git 설정(사용자 본인 계정)으로 남긴다.
- 형식: `타입(범위): 요약` — 예: `feat(order): 주문 생성 API + 금액 계산`, `fix(payment): 승인 중복 요청 차단`, `docs: 결제 흐름 문서 추가`

## 6. 명령어

| 작업                    | 명령                                                                                   |
| ----------------------- | -------------------------------------------------------------------------------------- |
| 로컬 DB 실행            | `wsl.exe -e sh -lc "docker compose --env-file backend/.env up -d"` (프로젝트 루트에서) |
| 백엔드 빌드·단위 테스트 | `cd backend && ./gradlew build` (DB 불필요)                                            |
| 백엔드 통합 테스트      | `cd backend && ./gradlew integrationTest` (DB 실행 후)                                 |
| 백엔드 실행 (local)     | `cd backend && ./gradlew bootRun`                                                      |
| 프론트 개발 서버        | `cd frontend && npm run dev`                                                           |
| 프론트 빌드·린트        | `cd frontend && npm run build && npm run lint`                                         |

> **검증:** PR을 올리기 전에 바꾼 쪽의 빌드·테스트(백엔드는 DB 관련 변경이면 통합 테스트까지)·린트를 직접 실행하고, 실행한 명령과 결과를 PR 본문 "확인 방법"에 적는다. PR과 main 푸시는 GitHub Actions(`.github/workflows/ci.yml`)가 백엔드 `build`, 프론트 `lint`·`build`를 다시 검증한다. 통합 테스트는 CI에서 돌리지 않는다.

> Docker는 WSL2 Ubuntu 안에서 실행한다. Windows에서 직접 `docker` 명령을 치지 말고 위처럼 `wsl.exe`를 거친다. WSL은 현재 폴더를 그대로 이어받으므로 경로를 따로 적지 않는다. 포트는 WSL2가 자동으로 Windows localhost로 넘겨준다.
> 로컬 비밀값은 `backend/.env`에 둔다 (ADR 0013). 백엔드는 spring-dotenv로, docker compose는 `--env-file`로 같은 파일을 읽는다. 셸 환경 변수가 있으면 그 값이 먼저 적용된다.
> 다른 프로젝트의 PostgreSQL이 이미 5432를 쓰고 있으면 먼저 그 쪽을 멈춘다. ("password authentication failed"가 나면 이것부터 확인한다. 임시로 포트만 바꾸려면 `DB_PORT` 환경 변수로 호스트 포트를 바꿀 수 있다.)
> Gradle 실행에는 Java 17 이상이 필요하다. 컴파일은 Java 21로 하며, 로컬 JDK 21(`C:/Program Files/ojdkbuild/openjdk-21_windows-x64_bin/...`)을 `~/.gradle/gradle.properties`로 연결해 두었다. 없으면 Gradle이 자동으로 받는다.
