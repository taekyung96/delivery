# 0012. Spring Boot 4.2 · PostgreSQL 17

- 상태: 확정
- 날짜: 2026-12-15

## 배경

처음에는 익숙함을 기준으로 Spring Boot 3을 정했다. 초기 세팅 중 start.spring.io가 3.x 프로젝트를 더 이상 만들어 주지 않는 것을 보고 지원 기간을 확인했다.

- Spring Boot 3.5의 무료(OSS) 지원은 **2026-06-30에 끝났다.** 마지막 무료 버전은 3.5.16이고, 이후 보안 패치는 유료 상용 지원으로만 나온다.
- 결제를 다루는 새 프로젝트를 보안 패치가 나오지 않는 버전으로 시작할 수 없다.

## 결정

| 항목                        | 버전                     | 비고                                                      |
| --------------------------- | ------------------------ | --------------------------------------------------------- |
| Spring Boot                 | 4.2.0                    | 2026-11-19 배포. 4.2.0에서 문제가 생기면 4.1.3으로 내린다 |
| mybatis-spring-boot-starter | 4.1.0                    | Boot 4용                                                  |
| Java                        | 21 (Temurin 21.0.13.1+2) | CVE-2026-114938(Java4Shell) 수정 버전                     |
| PostgreSQL (로컬)           | 17                       | 컨테이너 `payment-postgres-17`, 포트 5432                 |

- Boot 4에서 바뀐 의존성 이름: `spring-boot-starter-webmvc`, `spring-boot-starter-flyway`, `spring-boot-starter-security-oauth2-client`, 웹 테스트용 `spring-boot-starter-webmvc-test`. `@WebMvcTest`는 `org.springframework.boot.webmvc.test.autoconfigure` 패키지로 옮겨졌다.

## 이유

- 코드가 뼈대뿐인 지금 올리는 비용이 가장 적다.
- 프레임워크를 고를 때 익숙함만이 아니라 **지원 기간**을 같이 확인해야 한다는 판단 기준을 남긴다.

## 결과

- Spring Framework 7, Spring Security 7, Hibernate 7을 쓴다. 블로그·예제 코드 중 Boot 3 기준인 것은 패키지·설정 이름이 다를 수 있다.
- 다른 프로젝트의 PostgreSQL이 5432를 쓰고 있으면 먼저 멈춘다.
- 규칙 위치: `.claude/rules/backend.md`, `CLAUDE.md` — 기술 스택, 명령어
