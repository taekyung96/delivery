# 0009. 실행 환경 프로파일 4개

- 상태: 확정 (규칙의 "키·비밀번호·DB 접속 정보" 항목은 일부 대체됨 → 0015)
- 날짜: 2026-12-15

## 결정

Spring 프로파일을 `local`, `dev`, `stg`, `prod` 4개로 나눈다.

| 항목      | local       | dev                 | stg                              | prod                             |
| --------- | ----------- | ------------------- | -------------------------------- | -------------------------------- |
| 용도      | 내 PC 개발  | 개발 서버 통합 확인 | 운영과 같은 구성으로 최종 확인   | 운영                             |
| WAS 대수  | 1           | 1                   | **2** (다중 WAS 문제 확인)       | 2                                |
| 파일 저장 | PC 폴더     | 서버 경로           | 서버 경로 (컨테이너 공통 마운트) | 서버 경로 (컨테이너 공통 마운트) |
| 토스 키   | 테스트      | 테스트              | 테스트                           | 테스트 (실결제 없음)             |
| 로그 레벨 | DEBUG (SQL) | DEBUG               | INFO                             | INFO                             |

```
backend/src/main/resources/
├── application.yml          # 공통
├── application-local.yml
├── application-dev.yml
├── application-stg.yml
└── application-prod.yml
```

## 규칙

- 키·비밀번호·DB 접속 정보는 yml에 직접 쓰지 않고 `${환경변수}`로만 넣는다. yml은 git에 올라간다.
- 구현체 선택(`FileStorage` 등)은 `@Profile`이 아니라 설정값(`file.storage` 등)으로 한다. 환경별 조합을 yml만으로 바꿀 수 있게 하기 위해서다.
- `stg`, `prod`에서는 Flyway `clean`을 막는다 (`spring.flyway.clean-disabled: true`). `clean`은 DB 전체를 지운다.
- 간편 로그인 Redirect URI는 환경별 도메인마다 카카오·네이버·구글 콘솔에 등록한다.

## 결과

- 서버 구성은 사이드 프로젝트 규모에 맞춰 줄일 수 있다. 예: local은 PC, dev·stg는 한 쌍의 서버에 Docker Compose로 함께, prod는 별도 한 쌍
- 규칙 위치: `.claude/rules/backend.md` — 프로파일
