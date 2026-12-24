# 0044. 접속 IP 판단과 기본 프로파일

- 상태: 확정
- 날짜: 2026-12-24

## 배경

보안 점검에서 두 가지를 확인했다.

- `forward-headers-strategy: framework`는 `X-Forwarded-For`의 첫 값을 접속 IP로 쓴다. 첫 값은 접속한 쪽이 마음대로 적을 수 있다. 45자가 넘는 값을 보내면 실패 이력 저장이 오류로 끝나 5회 실패 잠금(ADR 0020)도 걸리지 않았다.
- `application.yml`의 기본 프로파일이 `local`이라, 서버에서 프로파일을 빠뜨리면 샘플 사장님 계정과 `Secure` 없는 쿠키로 실행된다.

## 선택지

| 항목          | 선택지                                                                                                                                         |
| ------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| 접속 IP       | Nginx 설정에만 맡김 / **Tomcat이 믿는 프록시가 붙인 값만 읽음(`web-server`, 채택)** — 헤더의 오른쪽부터 읽어 믿는 프록시가 아닌 첫 주소를 쓴다 |
| 기본 프로파일 | 배포 때 주의 / 실행 명령마다 지정 / **`backend/config/application.yml`로 분리(채택)** — `bootRun`·STS는 그대로 쓰고 jar에는 들어가지 않는다    |

## 결정

1. `server.request.header.forwarded.strategy: web-server`를 쓴다.
2. IP 형식이 아닌 값은 `0.0.0.0`(알 수 없음)으로 기록한다.
3. jar를 프로파일 없이 실행하면 DB 주소가 없어 시작하지 못한다. 서버는 `SPRING_PROFILES_ACTIVE`로 `dev`·`stg`·`prod`를 지정한다.

## 결과

- Nginx는 `X-Forwarded-For`에 접속한 주소를 붙이고 `X-Forwarded-Proto`·`X-Forwarded-Host`·`X-Forwarded-Port`를 직접 정해 넘긴다.
- Tomcat은 기본으로 사설 IP 대역을 모두 믿는 프록시로 본다. 내부망에서 접속하는 사람은 IP를 꾸밀 수 있으므로, 배포할 때 `server.tomcat.remoteip.internal-proxies`를 Nginx 주소로 좁힌다.
- 서버에서 jar를 `backend/` 폴더 안에서 실행하면 `config/application.yml`이 읽힌다. 배포에는 jar만 둔다.
