# 인증 API

> 기준 ADR: [0006](../adr/0006-login-jwt-social.md), [0016](../adr/0016-email-login-jwt-csrf.md), [0020](../adr/0020-login-security.md)(잠금·비밀번호 정책·설정 링크). 사장님·운영자의 이메일 + 비밀번호 로그인, 손님 간편 로그인(ADR [0018](../adr/0018-social-login.md)), 토큰 재발급·로그아웃, 운영자의 사장님 계정 등록을 다룬다.

## 1. 공통 사항

- 모든 응답은 `{ success, data, error }` 형태로 감싼다(`ApiResponse`). 실패하면 `success: false`이고 `error.code`·`error.message`가 담긴다.
- Access·Refresh 토큰은 **응답 본문에 담지 않고 HttpOnly 쿠키로만** 내려준다. 화면은 `document.cookie`로 토큰 값을 읽을 수 없다.
- 로그인 상태(`userId`, `userName`, `userRole`)가 필요한 요청은 쿠키(또는 `Authorization: Bearer` 헤더)로 인증한다.
- `POST`·`PUT`·`DELETE` 등 쓰기 요청은 모두 `X-XSRF-TOKEN` 헤더가 필요하다. 없거나 쿠키 값과 다르면 `CSRF_INVALID`(403)를 받는다. 화면은 요청 전에 `XSRF-TOKEN` 쿠키가 없으면 `GET /api/auth/csrf`로 먼저 받는다.

## 2. API 목록

| 메서드·경로 | 권한 | 요청 | 응답 `data` | 쿠키 |
| --- | --- | --- | --- | --- |
| `GET /api/auth/csrf` | 모두 | — | `null` | `XSRF-TOKEN` 설정 |
| `POST /api/auth/login` | 모두 | `{ email, password }` | `{ user, otpStep }` (§3) | `ACCESS_TOKEN`(`Path=/`), `REFRESH_TOKEN`(`Path=/api/auth`) 설정. 2차 인증 대상이면 `OTP_PENDING`만 |
| `POST /api/auth/refresh` | 모두 | `REFRESH_TOKEN` 쿠키 | `AuthUser` | 두 토큰 새로 설정(로테이션) |
| `POST /api/auth/activity` | `ADMIN` | `REFRESH_TOKEN` 쿠키 | `{ idleMinutes }` | Access 토큰만 새로 설정. 살아 있는 세션이 아니면 401 |
| `POST /api/auth/logout` | 모두 | `REFRESH_TOKEN` 쿠키(없어도 됨) | `null` | 두 토큰 삭제(값 비우고 `Max-Age=0`) |
| `GET /api/auth/me` | 로그인 | — | `AuthUser` | — |
| `POST /api/auth/password` | 로그인 | `{ currentPassword, newPassword }` | `AuthUser` | 두 토큰 새로 설정. 다른 기기의 토큰은 모두 폐기 |
| `GET /api/auth/password-setup/{token}` | 모두 | — | `{ userName, expiresAt }` | — |
| `POST /api/auth/password-setup` | 모두 | `{ token, newPassword }` | `{ userName }` | 없음 (로그인시키지 않음) |
| `POST /api/admin/owners` | `ADMIN` | `{ email, userName }` | `{ userId, userName, mailSent, setupUrl? }` | — |
| `POST /api/admin/owners/{userId}/password-setup-link` | `ADMIN` | — | `{ userId, userName, mailSent, setupUrl? }` | — |
| `POST /api/admin/users/{userId}/suspend` | `ADMIN` | — | `null` | — (대상의 토큰 전부 폐기) |
| `POST /api/admin/users/{userId}/activate` | `ADMIN` | — | `null` | — |

- `AuthUser` = `{ userId, userName, userRole, passwordChangeReason, passwordExpiresAt }`. `userRole`은 `CUSTOMER`·`OWNER`·`ADMIN` 중 하나, `passwordChangeReason`은 `EXPIRED`(바꾼 지 90일 경과)·`INITIAL`(운영자 초기 비밀번호)·`null`. **막아야 할 때만** 값이 있다 — `EXPIRED`는 만료된 뒤 새로 로그인한 세션만이고, 로그인 중에 90일이 지나면 `null`이다. `/me`는 Access 토큰의 `pwd_change`를 따른다. `passwordExpiresAt`은 안내용 만료 일시(바꾼 일시 + 90일, 손님은 `null`) (ADR [0035](../adr/0035-admin-idle-logout-password-expiry.md)).
- `passwordChangeReason`이 있으면 비밀번호를 바꾸기 전까지 아래 6개 외의 요청은 `PASSWORD_CHANGE_REQUIRED`(403)로 막힌다: `POST /api/auth/password`, `POST /api/auth/logout`, `GET /api/auth/me`, `GET /api/auth/csrf`, `POST /api/auth/refresh`, `POST /api/auth/activity`. 화면은 이 오류를 받으면 비밀번호 변경 화면으로 보낸다.
- `setupUrl`은 메일을 보내지 못했고 `app.mail.expose-setup-url-when-unsent=true`(local 프로파일만)일 때만 담긴다.
- 정지·해제 대상은 사장님만이다. 운영자 자신이나 다른 역할이면 `FORBIDDEN`.
- `POST /api/auth/login`·`refresh`·`logout`·`password-setup`은 비로그인 상태에서도 호출할 수 있게 `permitAll`이다(로그인 전이거나, 만료된 토큰으로도 로그아웃할 수 있어야 하기 때문).

## 3. 요청·응답 형태

### `POST /api/auth/login`

```json
// 요청
{ "email": "owner1@test.com", "password": "owner-pass-1" }

// 성공 응답 (쿠키 2개도 함께 설정됨)
{ "success": true, "data": { "user": { "userId": 3, "userName": "테스트 사장님", "userRole": "OWNER", "passwordChangeReason": null }, "otpStep": null }, "error": null }

// 2차 인증이 켜져 있고 운영자 — 아직 로그인이 아니다. otpStep은 CODE(코드 입력) 또는 SETUP(인증 앱 연결)
{ "success": true, "data": { "user": null, "otpStep": "CODE" }, "error": null }

// 실패 응답 — 이메일 없음·비밀번호 틀림 모두 같은 메시지 (가입 여부를 알 수 없게 함). 3번째 실패부터 failureCount
{ "success": false, "data": null, "error": { "code": "LOGIN_FAILED", "message": "이메일 또는 비밀번호가 맞지 않아요", "details": { "failureCount": 3 } } }

// 5번째 실패 또는 잠금 중 — 맞는 비밀번호여도 거부
{ "success": false, "data": null, "error": { "code": "LOGIN_LOCKED", "message": "로그인을 잠시 할 수 없어요", "details": { "lockedUntil": "2026-12-21T14:30:00+09:00" } } }

// 비밀번호는 맞지만 정지된 계정 (틀리면 LOGIN_FAILED와 같음)
{ "success": false, "data": null, "error": { "code": "ACCOUNT_SUSPENDED", "message": "이용이 정지된 계정이에요" } }
```

- **잠금 규칙** (ADR 0020): 그 이메일의 마지막 성공 또는 잠금 시작 이후 실패가 5번이면 30분 잠근다. 없는 이메일도 똑같이 세고 잠근다. `details`는 값이 없으면 생략된다.

### 운영자 2차 인증 `/api/auth/otp/**` (ADR [0033](../adr/0033-admin-otp.md))

비로그인으로 부르며 CSRF를 검사한다. 로그인 응답의 `OTP_PENDING` 쿠키(HttpOnly·SameSite=Lax·`Path=/api/auth`, 10분)가 필요하고, 없거나 만료·비밀번호 변경·재연결 뒤면 `OTP_SESSION_EXPIRED`(401).

| 메서드·경로 | 요청 | 응답 | 쿠키 |
| --- | --- | --- | --- |
| `POST /api/auth/otp/verify` | `{ code }` (숫자 6자리) | `{ user, otpStep: null }` | 로그인 쿠키 2개, `OTP_PENDING` 삭제 |
| `POST /api/auth/otp/recovery` | `{ recoveryCode }` (대소문자·하이픈·공백 무시) | `{ user: null, otpStep: "SETUP" }` | 복구 통과 표시를 담은 `OTP_PENDING` |
| `POST /api/auth/otp/setup` | — | `{ otpauthUri, secretKey }` | — |
| `POST /api/auth/otp/setup/confirm` | `{ code }` | `{ recoveryCodes[10], user }` | 로그인 쿠키 2개, `OTP_PENDING` 삭제 |

- `setup`·`confirm`은 연결이 없거나 복구 코드로 통과한 경우만 된다. 아니면 `FORBIDDEN`.
- 코드·복구 코드가 틀리면 `OTP_MISMATCH`(401, `details.failureCount`). 비밀번호 실패와 합쳐 5번이면 `LOGIN_LOCKED`(423).
- 같은 계정의 확인 요청이 겹치면 `REQUEST_IN_PROGRESS`(409).
- 비밀키·복구 코드가 담긴 응답은 멱등 응답으로 저장하지 않고 로그에 남기지 않는다.

### `POST /api/auth/password`

```json
// 요청
{ "currentPassword": "old-Pass-1", "newPassword": "Newpass12!" }

// 실패 — 현재 비밀번호 틀림 (30분 안에 5번이면 토큰을 모두 폐기해 다시 로그인해야 함)
{ "success": false, "data": null, "error": { "code": "CURRENT_PASSWORD_MISMATCH", "message": "현재 비밀번호가 맞지 않아요" } }
```

- 새 비밀번호 규칙: 영문 대문자·소문자·숫자·특수문자 중 3종 이상 8자 이상 또는 2종 이상 10자 이상, 64자·72바이트 이하. 흔한 비밀번호(544개)·이메일 `@` 앞부분(4자 이상) 포함이면 `PASSWORD_POLICY_VIOLATION`, 현재와 같으면 `PASSWORD_SAME_AS_CURRENT`, 최근 3개와 같으면 `PASSWORD_REUSED`.
- 성공하면 `credentials_changed_at`이 갱신돼, 이 시각 이전에 발급된 Access 토큰은 다른 기기에서 바로 거부된다.

### `GET /api/auth/password-setup/{token}` · `POST /api/auth/password-setup`

```json
// GET 성공 — 화면에 이름과 링크 만료 시각을 보여 준다
{ "success": true, "data": { "userName": "테스트 사장님", "expiresAt": "2026-12-21T15:30:00+09:00" }, "error": null }

// 만료·사용됨·없는 토큰 모두 같은 응답
{ "success": false, "data": null, "error": { "code": "INVALID_SETUP_TOKEN", "message": "링크가 만료됐거나 이미 사용됐어요" } }

// POST 요청 — 규칙은 비밀번호 변경과 같다
{ "token": "…", "newPassword": "Newpass12!" }
```

- 링크는 발급 후 1시간, 한 번만 쓸 수 있다. 새 링크를 발급하면 이전 링크는 무효가 된다. 토큰은 DB에 SHA-256 해시로만 저장한다.

운영자 계정의 설정 링크는 `/admin/password/setup?token=…`이고 API는 같다 (ADR 0037).

### `POST /api/admin/owners`

```json
// 요청 — 비밀번호는 받지 않는다. 사장님이 메일의 설정 링크로 직접 정한다 (ADR 0020)
{ "email": "owner@example.com", "userName": "테스트 사장님" }

// 성공 응답 — 메일 발송 실패면 mailSent=false (계정은 만들어짐, 재발송 API로 다시 보낸다)
{ "success": true, "data": { "userId": 3, "userName": "테스트 사장님", "mailSent": true }, "error": null }

// 실패 응답 — 같은 이메일(대소문자·앞뒤 공백 무시)이 이미 있으면
{ "success": false, "data": null, "error": { "code": "DUPLICATE_EMAIL", "message": "이미 등록된 이메일이에요" } }
```

## 4. 쿠키

| 이름            | 속성                                                          | 용도                            |
| --------------- | ------------------------------------------------------------- | ------------------------------- |
| `ACCESS_TOKEN`  | HttpOnly·SameSite=Lax·`Path=/`·30분(운영자는 자동 로그아웃 시각까지만) | JWT. 매 요청의 인증에 쓰인다    |
| `REFRESH_TOKEN` | HttpOnly·SameSite=Lax·`Path=/api/auth`·14일                   | 재발급·로그아웃 요청에만 실린다 |
| `XSRF-TOKEN`    | SameSite=Lax (HttpOnly 아님 — 화면이 읽어서 헤더에 넣어야 함) | CSRF 방어용 토큰                |

- 로컬(`local` 프로파일)은 http라 `Secure` 속성을 끈다(`auth.cookie.secure=false`). 그 외 프로파일은 `Secure`를 켠다.
- `REFRESH_TOKEN`의 `Path`가 `/api/auth`인 이유: 로그아웃(`/api/auth/logout`)도 Refresh 토큰을 받아 DB에서 폐기해야 하는데, 재발급 경로(`/api/auth/refresh`)로만 좁히면 로그아웃 요청에 쿠키가 실리지 않는다 (ADR 0016).

## 5. 오류 코드

| 코드                    | HTTP 상태 | 뜻                                                                              |
| ----------------------- | --------- | ------------------------------------------------------------------------------- |
| `INVALID_INPUT`         | 400       | 요청 값 검증 실패 (`@Valid`)                                                    |
| `UNAUTHORIZED`          | 401       | 로그인이 필요함 (토큰 없음·만료)                                                |
| `LOGIN_FAILED`          | 401       | 이메일 또는 비밀번호가 틀림 (3번째부터 `details.failureCount`)                  |
| `LOGIN_LOCKED`          | 423       | 5번 실패로 30분 잠김 (`details.lockedUntil`)                                    |
| `LOGIN_TOO_MANY_ATTEMPTS` | 429    | 같은 IP에서 10분 동안 30번 실패함. 비밀번호를 확인하지 않고 거절한다 (ADR 0046) |
| `ACCOUNT_SUSPENDED`     | 403       | 정지된 계정 (비밀번호가 맞을 때만)                                              |
| `IP_NOT_ALLOWED`        | 403       | 허용하지 않은 IP의 운영자 (비밀번호가 맞을 때만, ADR 0045). `details.clientIp`  |
| `PASSWORD_CHANGE_REQUIRED` | 403    | 비밀번호를 바꾸기 전에는 쓸 수 없는 API                                         |
| `PASSWORD_POLICY_VIOLATION` | 400   | 새 비밀번호가 조합 규칙·흔한 비밀번호·이메일 포함 검사에 걸림                   |
| `PASSWORD_SAME_AS_CURRENT` | 400    | 새 비밀번호가 현재와 같음                                                       |
| `PASSWORD_REUSED`       | 400       | 최근 3개 비밀번호와 같음                                                        |
| `CURRENT_PASSWORD_MISMATCH` | 400   | 비밀번호 변경 시 현재 비밀번호가 틀림                                           |
| `OTP_MISMATCH`          | 401       | 2차 인증 코드·복구 코드가 틀림 (`details.failureCount`)                         |
| `OTP_SESSION_EXPIRED`   | 401       | 2차 인증 임시 상태가 없거나 만료 — 비밀번호부터 다시                            |
| `OTP_NOT_REGISTERED`    | 409       | 내 인증 앱을 연결하지 않고 2차 인증을 켜려 함                                   |
| `INVALID_SETUP_TOKEN`   | 400       | 설정 링크가 만료·사용됨·없음                                                    |
| `INVALID_REFRESH_TOKEN` | 401       | Refresh 토큰이 없거나·만료·폐기됨 — 다시 로그인 필요                            |
| `FORBIDDEN`             | 403       | 로그인은 했지만 역할 권한이 없음                                                |
| `SESSION_IDLE`          | 401       | 운영자가 기준 시간 동안 사용하지 않음 — 다시 로그인                             |
| `CSRF_INVALID`          | 403       | `X-XSRF-TOKEN` 헤더가 없거나 쿠키 값과 다름 (권한 문제가 아니라 토큰이 낡은 것) |
| `MENU_FORBIDDEN`        | 403       | 운영자지만 그 메뉴 권한이 없음 (ADR 0037)                                       |
| `ROLE_IN_USE`           | 409       | 쓰는 운영자가 있는 권한은 삭제할 수 없음                                        |
| `ROLE_NAME_DUPLICATED`  | 409       | 같은 이름의 권한이 있음                                                         |
| `DUPLICATE_EMAIL`       | 409       | 사장님·운영자 등록 시 같은 이메일이 이미 있음                                          |
| `NOT_FOUND`             | 404       | 대상 없음 (없는 사용자, 매핑 없는 경로)                                         |

- `FORBIDDEN`과 `CSRF_INVALID`를 구분하는 이유: 전자는 그 역할로는 애초에 접근할 수 없는 API이고, 후자는 접근 권한은 있지만 CSRF 토큰이 오래됐거나 빠진 경우다. 화면은 `CSRF_INVALID`를 받으면 `GET /api/auth/csrf`로 토큰을 새로 받아 요청을 한 번 재시도한다.

## 6. Refresh 토큰 재발급 규칙

1. 쿠키의 Refresh 토큰 원문을 SHA-256 해시로 바꿔 `tb_refresh_token`에서 조회한다. 없으면 `INVALID_REFRESH_TOKEN`.
2. `UPDATE tb_refresh_token SET revoked_yn = 'Y' WHERE refresh_token_id = ? AND revoked_yn = 'N'`를 실행한다. 바뀐 행이 0이면 이미 폐기된 토큰이 재사용된 것이다.
    - **10초 유예**: 방금 폐기(교체)된 토큰이 10초 안에 다시 오면, 같은 쿠키를 공유하는 여러 탭이 거의 동시에 재발급을 시도한 정상 상황으로 보고 `INVALID_REFRESH_TOKEN`만 돌려준다. 전체 폐기는 하지 않는다.
    - 그보다 늦게(10초 이후) 재사용됐거나, 조회 시점엔 안 폐기였는데 막 폐기된 경우(동시 UPDATE 경합)가 아니라면 탈취로 보고 그 회원의 Refresh 토큰을 **모두** 폐기한다.
3. 토큰이 만료됐으면 `INVALID_REFRESH_TOKEN`.
4. 새 Access 토큰 + 새 Refresh 토큰을 발급한다(로테이션). 기존 토큰은 그대로 폐기 상태로 남는다. `last_active_at`·`password_expired_yn`은 새 행으로 그대로 옮긴다.
5. 운영자는 `last_active_at + ADMIN_IDLE_MINUTES + 2분`이 지났으면 새로 발급하지 않고 `SESSION_IDLE`(2번에서 폐기한 것은 유지). 화면은 이 응답을 받으면 로그아웃을 호출해 쿠키를 지우고 `/admin/login?reason=idle`로 간다.

- WAS가 여러 대여도 2번의 조건부 `UPDATE`가 DB에서 한 번만 성공하므로 동시 재발급이 안전하게 막힌다.
- 프론트(`lib/api/client.ts`)는 여러 요청이 동시에 401을 받아도 재발급 요청을 한 번만 보낸다. 재발급이 실패해도 원래 요청을 한 번 더 보낸다 — 다른 탭이 먼저 재발급해 쿠키가 이미 바뀌었을 수 있기 때문이다.

## 7. 손님 간편 로그인

JSON API가 아니라 **브라우저 이동(302 리다이렉트)** 으로 진행한다. 화면은 `<a href="/oauth2/authorization/kakao">`로 이동시키기만 한다.

| 단계 | 요청 | 처리 |
| ---- | ---- | ---- |
| 1 | `GET /oauth2/authorization/{id}` (`kakao`) | 인가 요청을 암호화 쿠키 `OAUTH2_AUTH_REQUEST`(5분)에 저장하고 제공자 로그인 화면으로 302 |
| 2 | `GET /login/oauth2/code/{id}?code=…&state=…` (제공자가 돌려보냄) | `state`를 쿠키와 대조 → 코드로 제공자 토큰·사용자 정보 조회 → 쿠키 삭제 |
| 3 | 성공 | `tb_social_account`로 회원 조회, 없으면 `CUSTOMER` 자동 가입 → `ACCESS_TOKEN`·`REFRESH_TOKEN` 쿠키 → `/`로 302 |
| 3 | 실패 (동의 취소 `error=access_denied`, `state` 불일치, 처리 오류) | `/login?error=social`로 302 |

- 받는 정보: 제공자 고유 ID, 닉네임(없으면 "손님"). 이메일은 받지 않는다.
- 로그인 이후는 이메일 로그인과 같다: `/api/auth/me`, `/api/auth/refresh`, `/api/auth/logout`.
- 세션(`JSESSIONID`)을 만들지 않는다. 제공자 토큰은 서버에 저장하지 않는다.
- 로컬 콜백 주소: `http://localhost:3000/login/oauth2/code/{id}` (Next 개발 서버가 Spring 8080으로 넘김). 개발자 콘솔 등록 값과 같아야 한다.

## 8. 사장님 계정 등록 (curl)

로컬(`local` 프로파일)에서는 서버가 시작할 때 샘플 사장님 계정(`owner1@test.com` / `owner-pass-1`, 규칙 검사 없이 직접 넣음)이 자동으로 만들어진다(`app.seed.local-sample.enabled`, ADR 0017). 아래 curl은 **그 외에 추가로** 사장님 계정을 등록할 때 쓴다.

운영자 화면은 아직 없다(ADR 0016). 아래 스크립트로 운영자 계정에 로그인한 뒤 사장님 계정을 등록하면 설정 링크 메일이 간다. 백엔드(`8080`)가 떠 있어야 한다. 운영자가 첫 로그인이면(`passwordChangeReason: "INITIAL"`) 화면 `/admin/login`에서 비밀번호부터 바꾼다.

```bash
# 백엔드(8080)가 떠 있을 때. 운영자 계정으로 로그인한 뒤 사장님을 등록한다
JAR=$(mktemp)
API=http://localhost:8080
xsrf() { awk '$6=="XSRF-TOKEN"{print $7}' "$JAR"; }

curl -s -c "$JAR" -b "$JAR" "$API/api/auth/csrf" > /dev/null
read -p "운영자 이메일: " ADMIN_EMAIL; read -s -p "운영자 비밀번호: " ADMIN_PASSWORD; echo
read -p "사장님 이메일: " OWNER_EMAIL; read -p "사장님 이름: " OWNER_NAME
curl -s -c "$JAR" -b "$JAR" -H "X-XSRF-TOKEN: $(xsrf)" -H "Content-Type: application/json" \
    -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" "$API/api/auth/login"; echo

curl -s -c "$JAR" -b "$JAR" -H "X-XSRF-TOKEN: $(xsrf)" -H "Content-Type: application/json" \
    -d "{\"email\":\"$OWNER_EMAIL\",\"userName\":\"$OWNER_NAME\"}" \
    "$API/api/admin/owners"; echo
rm -f "$JAR"
```

- `$JAR`(쿠키 저장 파일)로 CSRF·로그인 쿠키를 요청 사이에 이어간다. `xsrf()`는 그 파일에서 `XSRF-TOKEN` 값만 뽑는다.
- 운영자 이메일·비밀번호는 화면 입력(`read`)으로 받아 스크립트나 셸 기록에 평문으로 남지 않게 한다.
- 링크를 다시 보내려면 같은 방식으로 로그인한 뒤 `POST $API/api/admin/owners/{userId}/password-setup-link`를 호출한다.
