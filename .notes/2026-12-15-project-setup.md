# 프로젝트 초기 세팅 계획서

- 작성: 2026-12-15 (Opus 계획 → Sonnet 구현)
- 목표: `backend/`(Spring Boot)와 `frontend/`(Next.js) 뼈대, 로컬 DB용 Docker Compose를 만들고 **빌드가 통과하는 상태**로 둔다.
- 범위 밖: 테이블 마이그레이션(`V1__init_schema.sql`), 로그인·결제·주문 기능, 화면 구현. 이번에는 뼈대만 만든다.

## 0. 시작 전에 반드시 읽을 것

1. `CLAUDE.md` — 공통 규칙(주석, 들여쓰기 4칸, 커밋 규칙, 결제 안전 규칙)
2. `.claude/rules/backend.md` — 패키지 구조, 네이밍, JPA+MyBatis, 프로파일, 다중 WAS
3. `.claude/rules/frontend.md` — 폴더 구조, 공통화, 디자인 토큰 규칙
4. `.claude/rules/db.md` — Flyway, 이름 규칙
5. `docs/project-plan.md` — 전체 기획 (참고용)

## 1. 지켜야 할 것 (요약)

- **git 커밋을 하지 않는다.** 파일만 만든다. (사용자가 git 작성자 설정을 바꾼 뒤 직접 커밋한다)
- `docs/`, `CLAUDE.md`, `.claude/` 아래 파일은 수정하지 않는다. 단, `CLAUDE.md`의 "6. 명령어" 섹션만 채운다(아래 5장).
- `.env` 파일을 읽지 않는다. 값이 필요하면 `.env.example`만 만든다.
- `rm -rf`를 쓰지 않는다.
- 모든 언어 들여쓰기 **스페이스 4칸**.
- 주석은 **역할만 간결하게 한국어로**. 주관적 의견("이 방식이 더 깔끔하다")을 쓰지 않는다. 클래스·핵심 메서드에 역할 1~2줄.
- 로깅은 `@Slf4j` + `log`, `{}` 치환자. `System.out.println` 금지.
- 키·비밀번호는 yml에 직접 쓰지 않고 `${환경변수}`로만 넣는다.

## 2. 이 PC의 환경 (확인 완료)

| 도구       | 상태                                                                                                                    | 대응                                                                                                       |
| ---------- | ----------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------- |
| Java       | 기본 `java`는 **1.8**. JDK 17이 `C:/Program Files/ojdkbuild/openjdk-17_windows-x64_bin/jdk-17`에 있음. **Java 21 없음** | Gradle 실행은 `JAVA_HOME`을 JDK 17로 지정. 컴파일은 Gradle 툴체인(Java 21) + foojay 리졸버로 자동 다운로드 |
| Node / npm | v22.16.0 / 10.2.5                                                                                                       | 그대로 사용                                                                                                |
| Docker     | **설치 안 됨**                                                                                                          | `docker-compose.yml`만 만들고 실행 확인은 건너뜀. 결과 보고에 명시                                         |
| 셸         | Windows + Git Bash                                                                                                      | 경로는 `/` 사용                                                                                            |

## 3. backend/ — Spring Boot

### 3-1. 프로젝트 생성

- start.spring.io에서 생성해 `backend/`에 푼다. (예: `curl https://start.spring.io/starter.zip -d ... -o backend.zip` 후 압축 해제. 압축 파일은 끝나고 지운다)
- 설정값

| 항목             | 값                                                                                      |
| ---------------- | --------------------------------------------------------------------------------------- |
| 빌드             | Gradle - Groovy                                                                         |
| Spring Boot      | **3.x 중 최신 안정 버전** (4.x 아님)                                                    |
| Java             | 21                                                                                      |
| Group / Artifact | `com.example` / `delivery`                                                              |
| Package          | `com.example.delivery`                                                                  |
| Packaging        | **Jar**                                                                                 |
| 의존성           | web, data-jpa, mybatis, postgresql, flyway, security, oauth2-client, validation, lombok |

- Flyway PostgreSQL 지원 모듈 `org.flywaydb:flyway-database-postgresql`이 빠져 있으면 추가한다.
- `settings.gradle`에 foojay 툴체인 리졸버 플러그인을 넣어 Java 21을 자동으로 받게 한다. `build.gradle`의 `java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }`는 유지한다.

### 3-2. 패키지와 파일

```
backend/src/main/java/com/example/delivery/
├── DeliveryApplication.java
├── global/
│   ├── response/ApiResponse.java          # 공통 응답 (success, data, error)
│   ├── exception/
│   │   ├── ErrorCode.java                 # enum: 코드, HTTP 상태, 메시지
│   │   ├── BusinessException.java         # ErrorCode를 담는 런타임 예외
│   │   └── GlobalExceptionHandler.java    # @RestControllerAdvice, 컨트롤러 try-catch 대신 여기서 처리
│   ├── config/SecurityConfig.java         # 아래 3-4
│   └── util/                              # 비워 둠 (.gitkeep)
└── health/controller/HealthApiController.java   # GET /api/health
```

- `order`, `payment`, `store`, `member`, `code`, `file`, `auth` 도메인 패키지는 **이번에 만들지 않는다.** 기능을 만들 때 생긴다.
- `ApiResponse` 형태 (record 사용 가능):

```json
{ "success": true, "data": "ok", "error": null }
{ "success": false, "data": null, "error": { "code": "INVALID_INPUT", "message": "입력값을 확인해 주세요" } }
```

- `GlobalExceptionHandler`는 `BusinessException`, `MethodArgumentNotValidException`(→ INVALID_INPUT), 그 외 `Exception`(→ INTERNAL_ERROR, `log.error(msg, e)`)을 처리한다.
- `ErrorCode` 초기값: `INVALID_INPUT(400)`, `UNAUTHORIZED(401)`, `FORBIDDEN(403)`, `NOT_FOUND(404)`, `INTERNAL_ERROR(500)`. 메시지는 한국어 해요체.

### 3-3. 설정 파일 (프로파일 4개)

```
backend/src/main/resources/
├── application.yml          # 공통
├── application-local.yml
├── application-dev.yml
├── application-stg.yml
├── application-prod.yml
├── db/migration/            # 비워 둠 (.gitkeep). V1은 다음 작업
└── mapper/                  # 비워 둠 (.gitkeep)
```

- `application.yml` (공통)
    - `spring.profiles.default: local`
    - `spring.jpa.hibernate.ddl-auto: validate`, `spring.jpa.open-in-view: false`
    - `mybatis.mapper-locations: classpath:mapper/**/*.xml`, `mybatis.configuration.map-underscore-to-camel-case: true`
    - `server.forward-headers-strategy: framework` (Nginx 뒤에서 OAuth 콜백 주소가 내부 IP로 만들어지지 않게)
- DB 접속: 모든 프로파일에서 `${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}`. **local만** 기본값 허용: `${DB_URL:jdbc:postgresql://localhost:5432/delivery}`, 사용자 `delivery`, 비밀번호는 기본값 없이 `${DB_PASSWORD}`.
- 로그: local·dev는 `com.example.delivery: DEBUG`, stg·prod는 `INFO`.
- `stg`, `prod`: `spring.flyway.clean-disabled: true`
- 파일 저장 경로 자리만 둔다: `file.storage: local`, `file.local-path: ${FILE_LOCAL_PATH:./upload}`(local), 나머지 프로파일은 `${FILE_LOCAL_PATH}`.
- 토스·JWT·OAuth 키 항목은 **이번에 넣지 않는다.**

### 3-4. SecurityConfig (임시 최소 설정)

- `GET /api/health`만 `permitAll`, 나머지는 `authenticated`.
- `formLogin`, `httpBasic` 끔. 세션 사용 안 함(`SessionCreationPolicy.STATELESS`).
- CSRF는 이번에 끄되, 클래스 주석에 "쿠키 인증 도입 시(ADR 0006) CSRF 정책 재검토"를 남긴다.
- JWT 필터, OAuth2 로그인은 만들지 않는다.

### 3-5. 테스트

- start.spring.io가 만든 `contextLoads` 테스트는 DB가 없으면 실패한다. `@Disabled("로컬 DB(Docker) 준비 후 활성화")`를 붙인다.
- `HealthApiController`에 대한 `@WebMvcTest` 하나를 만든다: `GET /api/health` → 200, `success=true`, `data="ok"`. (Security 설정을 `@Import` 해서 permitAll이 실제로 동작하는지 확인)

## 4. frontend/ — Next.js

### 4-1. 프로젝트 생성

```bash
npx create-next-app@latest frontend --ts --tailwind --eslint --app --no-src-dir --import-alias "@/*" --use-npm
```

(질문이 나오면 기본값. Turbopack 등은 기본값 그대로)

### 4-2. 정리와 추가

- 루트에 `frontend/.prettierrc`: `{ "tabWidth": 4, "semi": true, "singleQuote": false }`. 생성된 파일들을 4칸으로 맞춘다(`npx prettier --write .`, prettier가 없으면 devDependency로 추가).
- 폴더 (빈 폴더는 `.gitkeep`):

```
frontend/
├── app/
│   ├── (customer)/page.tsx     # "/" 자리 표시 화면
│   ├── owner/page.tsx          # "/owner" 자리 표시 화면
│   ├── admin/page.tsx          # "/admin" 자리 표시 화면
│   ├── layout.tsx
│   └── globals.css             # 아래 4-3 토큰
├── components/common/
├── components/layout/
├── hooks/
├── lib/api/client.ts           # 아래 4-4
├── lib/utils/formatPrice.ts    # 23000 → "23,000원"
├── lib/constants/
└── types/api.ts                # ApiResponse<T> 타입
```

- 기본 `app/page.tsx`는 `(customer)/page.tsx`로 옮긴다(같은 `/` 경로가 두 개면 빌드 에러). 생성된 데모 화면·이미지(`public/*.svg` 등 Next 로고)는 지운다.
- 자리 표시 화면은 제목 한 줄 + 설명 한 줄. 토큰 클래스(`text-title-2`, `text-text-secondary` 등)를 써서 토큰이 적용되는지 보이게 한다.

### 4-3. globals.css 디자인 토큰 (Tailwind v4 `@theme`)

디자인 시스템(https://claude.ai/artifact/WCFcuX5w6bCAmbkpgrGrBN)의 값이다. **아래 값을 그대로** 옮긴다.

```css
@import "tailwindcss";

@theme {
    --color-*: initial;
    --color-white: #ffffff;
    --color-transparent: transparent;

    --color-primary: #1f5fe0;
    --color-primary-subtle: #eaf1ff;
    --color-primary-surface: #f5f8ff;
    --color-text-primary: #191f28;
    --color-text-secondary: #4e5968;
    --color-text-tertiary: #6b7684;
    --color-text-placeholder: #8b95a1;
    --color-text-on-primary: #ffffff;
    --color-text-button-secondary: #333d4b;
    --color-bg-page: #ffffff;
    --color-bg-subtle: #f9fafb;
    --color-bg-muted: #f2f4f6;
    --color-border-default: #e5e8eb;
    --color-border-strong: #d1d6db;
    --color-success: #0b7a55;
    --color-danger: #d92d20;
    --color-danger-text: #b42318;
    --color-danger-surface: #fdecec;
    --color-danger-strong-text: #7a1a12;
    --color-warning-surface: #fff4e5;
    --color-warning-text: #8a4b00;
    --color-warning-strong-text: #5c3200;
    --color-overlay: rgb(25 31 40 / 0.48);

    --font-sans: "Pretendard", "Noto Sans KR", system-ui, sans-serif;

    --radius-sm: 8px;
    --radius-md: 12px;
    --radius-lg: 14px;
    --radius-xl: 16px;
    --radius-2xl: 20px;
    --radius-3xl: 24px;

    --text-display: 32px;
    --text-display--line-height: 40px;
    --text-title-1: 26px;
    --text-title-1--line-height: 34px;
    --text-title-2: 24px;
    --text-title-2--line-height: 32px;
    --text-title-3: 22px;
    --text-title-3--line-height: 30px;
    --text-heading: 18px;
    --text-heading--line-height: 26px;
    --text-subheading: 17px;
    --text-subheading--line-height: 24px;
    --text-body: 16px;
    --text-body--line-height: 24px;
    --text-body-sm: 15px;
    --text-body-sm--line-height: 22px;
    --text-label: 14px;
    --text-label--line-height: 20px;
    --text-caption: 13px;
    --text-caption--line-height: 20px;
    --text-micro: 12px;
    --text-micro--line-height: 18px;
}

body {
    background: var(--color-bg-page);
    color: var(--color-text-primary);
    font-family: var(--font-sans);
}
```

- 간격(`--spacing`)은 **바꾸지 않는다.** Tailwind 기본 4px 단위를 그대로 쓴다.
- create-next-app이 넣은 Geist 글꼴 설정은 `layout.tsx`에서 지운다. Pretendard 웹폰트 연결은 이번 범위 밖(시스템 글꼴로 대체되어도 된다).

### 4-4. lib/api/client.ts

- `apiFetch<T>(path, init?)`: `NEXT_PUBLIC_API_BASE_URL`(기본 빈 문자열 = 같은 도메인) + path로 `fetch`, `credentials: "include"`, JSON 파싱 후 `ApiResponse<T>` 반환. 실패 응답이면 `ApiError`(code, message)를 던진다.
- 401 재발급 로직은 **이번에 넣지 않는다.** 함수 주석에 "ADR 0006: 401 시 /api/auth/refresh 재시도 예정"만 남긴다.
- `any` 금지.

### 4-5. 환경 변수

- `frontend/.env.example`: `NEXT_PUBLIC_API_BASE_URL=`
- 로컬 개발에서 `/api`를 Spring(8080)으로 넘기도록 `next.config.ts`에 `rewrites` 추가: `/api/:path*` → `http://localhost:8080/api/:path*` (개발 모드에서만).

## 5. 루트

- `docker-compose.yml` (로컬 개발용 DB만):
    - 서비스 `postgres`: 이미지 `postgres:16`, 포트 `5432:5432`, 환경 변수 `POSTGRES_DB=delivery`, `POSTGRES_USER=delivery`, `POSTGRES_PASSWORD=${DB_PASSWORD}`, 볼륨 `./.data/postgres:/var/lib/postgresql/data`
- 루트 `.env.example`: `DB_PASSWORD=`, `DB_URL=jdbc:postgresql://localhost:5432/delivery`, `DB_USERNAME=delivery`, `FILE_LOCAL_PATH=./upload`
- `.gitignore`에 `.data/`, `backend/upload/` 추가 (기존 항목은 유지)
- `CLAUDE.md`의 "## 6. 명령어" 섹션 안내 문구를 아래 표로 교체:

| 작업                | 명령                                           |
| ------------------- | ---------------------------------------------- |
| 로컬 DB 실행        | `docker compose up -d`                         |
| 백엔드 빌드·테스트  | `cd backend && ./gradlew build`                |
| 백엔드 실행 (local) | `cd backend && ./gradlew bootRun`              |
| 프론트 개발 서버    | `cd frontend && npm run dev`                   |
| 프론트 빌드·린트    | `cd frontend && npm run build && npm run lint` |

(Gradle 실행에 Java 17 이상이 필요하다는 한 줄 메모를 표 아래에 추가)

## 6. 검증 (모두 실행하고 결과를 보고)

- [ ] `cd backend && JAVA_HOME="C:/Program Files/ojdkbuild/openjdk-17_windows-x64_bin/jdk-17" ./gradlew build` 통과 (Java 21 툴체인 자동 다운로드 포함)
- [ ] `cd frontend && npm run build` 통과
- [ ] `cd frontend && npm run lint` 통과
- [ ] Docker는 설치되어 있지 않으므로 `docker compose`와 `bootRun`(DB 필요)은 **실행하지 않고** 보고서에 "미검증"으로 적는다.
- [ ] Java 21 자동 다운로드가 실패하면 우회하지 말고(예: 17로 낮추기 금지) 실패 내용을 그대로 보고한다.

## 7. 결과 보고 형식

1. 만든 파일 트리 (backend, frontend, 루트 각각 핵심만)
2. 선택한 버전: Spring Boot, Gradle, Next.js, Tailwind, React
3. 검증 결과: 명령별 통과/실패 + 실패 시 핵심 에러
4. 계획서와 다르게 한 것과 이유
5. 사용자가 직접 해야 할 일 (예: Docker Desktop 설치)

## 변경 (2026-12-15, 작업 중 전달)

- Docker는 **WSL2 Ubuntu 안에 설치되어 있음** (Docker 29.5.3, Compose v5.1.4). Git Bash에서 `wsl.exe -e sh -lc "cd /mnt/c/ClaudeCode/payment && docker compose up -d"` 형태로 실행한다.
- `docker-compose.yml`은 바인드 마운트(`./.data/postgres`) 대신 **이름 있는 볼륨**(`postgres-data`)을 쓴다. `/mnt/c`(Windows 디스크)에 PostgreSQL 데이터를 두면 권한 문제가 생기기 때문이다.
- 검증에 DB 실행·`bootRun`·`/api/health` 호출을 추가한다. 비밀번호는 임시값을 명령에 직접 넘기고 `.env`는 만들지 않는다.

## 변경 2 (2026-12-15) — Spring Boot 4.2, PostgreSQL 17

### 이유
- Spring Boot 3.5는 **2026-06-30에 무료(OSS) 지원이 끝났다.** 3.5.16이 마지막 무료 버전이고, 이후 보안 패치는 유료 지원으로만 나온다. 결제를 다루는 새 프로젝트를 지원 종료 버전으로 시작하지 않는다.
- 로컬 DB는 PostgreSQL 17로 한다(사용자 결정).

### 버전 (Maven Central 확인, 둘 다 2026-11-19 배포)

| 항목 | 값 |
| --- | --- |
| Spring Boot | **4.2.0** |
| mybatis-spring-boot-starter | **4.1.0** (Boot 4.1.0 기준으로 빌드됨. 4.2에서 동작은 검증으로 확인) |
| Java | 21 (변경 없음) |

- 4.2.0에서 MyBatis 자동 설정이 깨지면 **Spring Boot 4.1.3**으로 내리고 이유를 보고한다. 다른 우회는 하지 않는다.

### Boot 4에서 바뀌는 의존성 이름 (공식 저장소 확인)

| Boot 3 | Boot 4 |
| --- | --- |
| `spring-boot-starter-web` | `spring-boot-starter-webmvc` |
| `flyway-core` 직접 추가 | `spring-boot-starter-flyway` + `org.flywaydb:flyway-database-postgresql` |
| `spring-boot-starter-oauth2-client` | `spring-boot-starter-security-oauth2-client` |
| 테스트: `spring-boot-starter-test` | `spring-boot-starter-test` + `spring-boot-starter-webmvc-test` (+ `spring-boot-starter-security-test`) |
| `org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest` | `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` |

- `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-validation`은 이름이 그대로다.
- 그 밖에 컴파일 오류가 나면 Boot 4 마이그레이션 가이드 기준으로 고치고, 바꾼 내용을 보고한다.

### PostgreSQL 17
- `docker-compose.yml`의 이미지를 `postgres:17`로 바꾼다.
- 볼륨 이름을 `postgres-data` → **`postgres17-data`**로 바꾼다. 16으로 만든 기존 볼륨은 17에서 열리지 않기 때문이다. 기존 볼륨은 **지우지 않는다**(삭제 여부는 사용자가 정한다).
- 실행 전에 이전 컨테이너를 멈춘다: `docker compose down` (**`-v` 금지**, 볼륨은 남긴다).

### 검증 (모두 실행)
1. `./gradlew clean build` 통과 (JAVA_HOME은 JDK 17 또는 21. 로컬 JDK 21 `C:/Program Files/ojdkbuild/openjdk-21_windows-x64_bin/jdk-21.0.13.1+2`이 설치되어 Gradle이 인식함)
2. WSL에서 DB 실행: `wsl.exe -e sh -lc "cd /mnt/c/ClaudeCode/payment && DB_PASSWORD=local-dev-pw docker compose up -d"`
3. 서버 실행 후 `curl http://localhost:8080/api/health` → `{"success":true,"data":"ok","error":null}`
4. DB가 떠 있는 상태에서 `DeliveryApplicationTests`의 `@Disabled`를 빼고 `contextLoads`가 통과하는지 확인. 통과하면 `@Disabled`를 뺀 채로 두되, DB가 없으면 실패하므로 테스트 이름이나 주석에 "로컬 DB 필요"를 적는다. 실패하면 다시 붙이고 원인을 보고한다.
5. 검증이 끝나면 **직접 띄운 서버 프로세스만** 종료한다(PID로). `taskkill /IM java.exe` 같은 전체 종료는 하지 않는다. DB 컨테이너는 켜 둔다.
6. `CLAUDE.md` 6장 명령어의 DB 실행 줄을 위 WSL 형태로 바꾸고(비밀번호는 빼고 "DB_PASSWORD 환경 변수 필요"라고 적음), "Docker는 WSL2 Ubuntu 안에서 실행" 한 줄과 "Gradle 실행에는 Java 17 이상, 컴파일은 Java 21" 메모를 정리한다. 6장 외에는 고치지 않는다.

## 변경 3 (2026-12-15) — 포트, 이름, 테스트 분리, 검증 재개

### 상황
- C 드라이브 공간 확보(여유 24GB), WSL 재시작 완료, WSL 쓰기 정상.
- 5432를 쓰던 다른 프로젝트 `postgres17`은 **사용자가 멈춤**. `cms-postgres`는 삭제됨.

### 결정
- DB 포트는 **기본 5432**. `${DB_PORT:-5432}` 덮어쓰기는 유지한다. `application-local.yml`의 기본 URL도 5432 그대로 둔다.
- 컨테이너 이름 `payment-postgres-17`, 볼륨 이름 `payment-postgres-17-data` (compose에 반영 완료). 이전 볼륨 `payment_postgres-data`, `payment_postgres17-data`는 **건드리지 않는다**.
- **테스트 분리**
    - DB가 필요한 테스트에는 `@Tag("integration")`을 붙인다. 지금은 `DeliveryApplicationTests`(`contextLoads`). `@Disabled`는 뺀다.
    - `build.gradle`: 기본 `test` 작업은 `excludeTags "integration"`, 새 작업 `integrationTest`(Test 타입)는 `includeTags "integration"`, `group = "verification"`, 설명 한 줄. `check`에는 연결하지 않는다(평소 `build`가 DB 없이 통과해야 하므로).
    - `@Tag` 문자열은 상수로 한 곳에 둔다: `src/test/java/com/example/delivery/support/TestTags.java`의 `INTEGRATION = "integration"`. 테스트에서는 `@Tag(TestTags.INTEGRATION)`.
    - `.claude/rules/backend.md`의 테스트 규칙은 Opus가 고친다(서브에이전트는 수정하지 않는다).

### 검증 (모두 실행, JAVA_HOME은 JDK 21 `C:/Program Files/ojdkbuild/openjdk-21_windows-x64_bin/jdk-21.0.13.1+2`)
1. `./gradlew clean build` — **DB 없이** 통과해야 한다. (DB를 띄우기 전에 실행)
2. `wsl.exe -e sh -lc "cd /mnt/c/ClaudeCode/payment && DB_PASSWORD=local-dev-pw docker compose up -d"` → `payment-postgres-17` 컨테이너가 5432로 뜨는지, `pg_isready` 확인
3. `DB_PASSWORD=local-dev-pw ./gradlew integrationTest` 통과
4. 서버 실행(`bootRun` 또는 `bootJar` 후 `java -jar`) → `curl http://localhost:8080/api/health` 응답 확인 → **띄운 프로세스만 PID로 종료**
5. `cd frontend && npm run build && npm run lint` 다시 통과 확인 (변경은 없지만 디스크 문제 이후 재확인)
6. `CLAUDE.md` 6장만 정리: DB 실행(WSL 형태, DB_PASSWORD 필요), 백엔드 빌드(`build`=DB 불필요), 통합 테스트(`integrationTest`=DB 필요), 서버 실행, 프론트 명령. 메모: Docker는 WSL2 Ubuntu 안에서 실행 / 다른 프로젝트 PostgreSQL이 5432를 쓰고 있으면 먼저 멈춘다("password authentication failed"가 나면 이것부터 확인) / Gradle 실행 Java 17+, 컴파일 Java 21.
- 디스크 여유가 2GB 아래로 떨어지면 즉시 멈추고 보고한다.
