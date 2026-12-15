# 0013. 로컬 비밀값 관리 — backend/.env + spring-dotenv

- 상태: 확정 (운영 주입 방식은 배포 작업 때 별도 ADR로 정한다)
- 날짜: 2026-12-15

## 배경

yml에는 `${DB_PASSWORD}` 같은 자리만 두고 실제 값은 코드 밖에서 넣는다(ADR 0009). 로컬에서는 STS·`bootRun`을 실행할 때마다 값을 넣어 줘야 하는데, 실행 설정마다 손으로 입력하면 번거롭고 실행 방법마다 값이 어긋날 수 있다.

## 선택지

| 선택지                                   | 내용                             | 판단                                                                |
| ---------------------------------------- | -------------------------------- | ------------------------------------------------------------------- |
| IDE 실행 설정에 직접 입력                | 코드 변경 없음                   | 실행 설정마다 반복, 터미널 `bootRun`에는 적용 안 됨                 |
| `spring.config.import`로 `.env` 읽기     | Spring 기본 기능, 의존성 없음    | 가능. 팀이 익숙하지 않음                                            |
| **spring-dotenv** (`springboot4-dotenv`) | `.env`를 Spring 설정 소스로 등록 | 사용 경험이 있고, 운영에서 경로를 지정해 같은 방식으로도 쓸 수 있음 |

## 결정

- 로컬 비밀값은 **`backend/.env`** 에 둔다. 내장 톰캣은 `backend/`에서 실행되므로 별도 경로 설정 없이 읽힌다.
- 백엔드는 spring-dotenv 5.1.0(`springboot4-dotenv`)으로 읽는다. 의존성 범위는 `implementation`으로 둔다.
    - 운영에서 `.env` 경로를 실행 옵션으로 넘기는 방식(`-Dspringdotenv.directory=...`)을 쓸지, Docker `env_file`로 환경 변수를 넣을지 아직 정하지 않았다. 어느 쪽이든 다시 바꿀 필요가 없도록 운영 jar에도 포함한다.
- 실제 환경 변수가 `.env`보다 먼저 적용된다. 운영에서 환경 변수로 넣으면 `.env`는 쓰이지 않는다.
- 로컬 DB 컨테이너도 같은 파일을 쓴다: `docker compose --env-file backend/.env up -d`
- 프론트는 Next.js가 기본으로 읽는 `frontend/.env.local`을 쓴다.
- `.env`는 `.gitignore`로 제외하고, 항목 목록은 `.env.example`로 커밋한다.

## 결과

- 비밀값 파일이 한 곳(`backend/.env`)이라 백엔드와 DB 컨테이너의 비밀번호가 어긋나지 않는다.
- `POSTGRES_PASSWORD`는 DB 볼륨을 처음 만들 때만 적용된다. 나중에 `DB_PASSWORD`를 바꾸면 볼륨을 다시 만들어야 한다.
- 규칙 위치: `CLAUDE.md` — 6. 명령어
