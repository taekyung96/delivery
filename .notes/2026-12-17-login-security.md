# 로그인 보안 계획 — 잠금·비밀번호 정책·로그인 이력·비밀번호 설정 링크

**대상:** 사장님·운영자 이메일 로그인(비밀번호를 우리가 관리하는 계정). 손님 간편 로그인은 로그인 이력·마지막 로그인 일시만 적용.
**기준 ADR:** 0006, 0010, 0015, 0016, 0019(명명 규칙). 이번에 **ADR 0020**을 쓴다.
**확인한 시안 파일:** `OwnerLogin.dc.html`, `OwnerMobileLogin.dc.html`(카드·입력칸·오류 문구 규격). 새 시안은 §5.

## 0. 결정 (사용자 확정 2026-12-16)

| #   | 결정           | 내용                                                                                                                                                                |
| --- | -------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| S1  | 잠금           | **5회 연속 실패 → 30분 잠금.** 잠금 중에는 맞는 비밀번호도 거부. 성공하면 연속 실패 수 초기화                                                                       |
| S2  | 변경 주기      | 비밀번호 바꾼 지 **90일**이 지나면 로그인 직후 변경 화면으로. 변경 전에는 다른 기능 사용 불가 (건너뛰기 없음)                                                       |
| S3  | 최초 변경      | 운영자 계정(환경 변수 `ADMIN_PASSWORD`로 생성)은 첫 로그인에서 변경 필수. 사장님은 초기 비밀번호 없이 **설정 링크**로 직접 정함(S6)                                 |
| S4  | 조합 규칙      | 영문 대문자·소문자·숫자·특수문자 중 **3종 이상 8자 이상** 또는 **2종 이상 10자 이상**, 64자·72바이트 이하, 현재 비밀번호와 같으면 거부 (KISA 기준)                  |
| S5  | 이력           | 모든 로그인 시도(성공·실패, 이메일·간편)를 `tb_user_login_history`에 기록, 1년 이상 보관. `tb_user.last_login_at` 갱신                                              |
| S6  | 설정 링크 메일 | 운영자가 사장님 계정을 만들면 **비밀번호 설정 링크**(1회용, **1시간**)를 메일로 보낸다. 초기 비밀번호를 메일에 적지 않는다. Gmail SMTP(서비스 전용 계정 + 앱 비밀번호) |
| S7  | 2단계 인증     | 보류 (운영자 화면 작업 때 다시 검토)                                                                                                                                |

## 1. 설계 판단 (권장안 그대로 사용자 승인 2026-12-16)

추가 결정(2026-12-16): 설정 링크 유효 시간 **1시간**(계정 생성·운영자 재발송 모두). **셀프 재설정 없음** — 로그인 화면 "비밀번호를 잊으셨나요?"는 지금처럼 운영자 문의 안내만 펼친다. 만료·사용됨·잘못된 링크는 모두 시안 O8-2 화면("링크가 만료됐어요" + 로그인 화면으로).

| #   | 질문                      | 권장                                                                                                                                                                                                   | 이유                                                                                                    |
| --- | ------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------- |
| D1  | 잠금 상태를 어디에 두나   | **로그인 이력에서 계산** — 이메일 해시 기준 최근 시도 5건이 모두 실패이고 5번째 실패가 30분 안이면 잠금. `tb_user`에 실패 횟수 컬럼을 두지 않는다                                                      | 가입되지 않은 이메일도 똑같이 잠겨서 **응답으로 가입 여부를 알 수 없다**. 다중 WAS에서도 DB 하나만 본다 |
| D2  | 실패 안내                 | 3번째 실패부터 "비밀번호가 N번 틀렸어요. 5번 틀리면 30분 동안 로그인할 수 없어요", 잠기면 "HH:mm 이후에 다시 시도해 주세요"                                                                            | 가입 여부와 무관하게 같은 문구(D1)                                                                      |
| D3  | 변경 강제를 어디서 막나   | **서버에서 막는다.** 변경이 필요한 계정은 Access 토큰에 `pwd_change` 표시를 넣고, 필터가 비밀번호 변경·로그아웃·`/me`·CSRF 외 요청을 `PASSWORD_CHANGE_REQUIRED`(403)로 거부. 변경하면 토큰을 다시 발급 | 화면 이동만으로 막으면 API를 직접 부르면 우회된다                                                       |
| D4  | 사장님 등록 API           | 요청에서 `password`를 뺀다 → 비밀번호 없이 계정 생성 + 설정 링크 발급·메일. 운영자가 재발송할 수 있는 API 추가(`POST /api/admin/owners/{userId}/password-setup-link`, "비밀번호를 잊으셨나요?" 대체)   | 운영자가 사장님 비밀번호를 알 필요가 없다                                                               |
| D5  | 메일이 설정되지 않은 로컬 | `MAIL_PASSWORD`가 없으면 발송을 건너뛰고 **local 프로파일에서만** 등록 API 응답에 설정 링크를 담는다. 로그에는 남기지 않는다                                                                           | 토큰 원문 로그 금지(ADR 0016) 유지 + 로컬 확인 가능                                                     |
| D6  | 손님                      | 로그인 이력(`login_type`=KAKAO·NAVER·GOOGLE)과 `last_login_at`만                                                                                                                                       | 비밀번호가 없다                                                                                         |

## 2. DB (V3 마이그레이션, ADR 0019 이름 규칙)

### `tb_user` 컬럼 추가

| 컬럼                          | 타입                         | 뜻                                                                          |
| ----------------------------- | ---------------------------- | --------------------------------------------------------------------------- |
| `last_login_at`               | timestamptz NULL             | 마지막 로그인 성공 일시                                                     |
| `password_changed_at`         | timestamptz NULL             | 비밀번호를 마지막으로 정한 일시. 기존 비밀번호 계정은 `created_at`으로 채움 |
| `password_change_required_yn` | char(1) NOT NULL DEFAULT 'N' | 다음 로그인 때 변경 필수(운영자 초기 비밀번호)                              |

### `tb_user_login_history` (새 테이블)

| 컬럼               | 타입                       | 뜻                                                                                          |
| ------------------ | -------------------------- | ------------------------------------------------------------------------------------------- |
| `login_history_id` | bigserial PK               |                                                                                             |
| `user_id`          | bigint NULL FK → `tb_user` | 알 수 없는 이메일이면 NULL                                                                  |
| `user_email_hash`  | varchar(64) NULL           | 이메일 로그인 시도의 이메일 해시(HMAC). 잠금 계산 기준. 간편 로그인은 NULL                  |
| `login_type`       | varchar(20)                | EMAIL · KAKAO · NAVER · GOOGLE                                                              |
| `success_yn`       | char(1)                    |                                                                                             |
| `failure_reason`   | varchar(30) NULL           | BAD_CREDENTIALS · LOCKED · SOCIAL_ERROR                                                     |
| `client_ip`        | varchar(45)                | IPv6 포함. 프록시 뒤에서는 `X-Forwarded-For`(Spring `forward-headers-strategy`)가 반영된 값 |
| `user_agent`       | varchar(500) NULL          | 500자 넘으면 자름                                                                           |
| `created_at`       | timestamptz                | 시도 일시                                                                                   |

- 인덱스: `idx_tb_user_login_history_user_email_hash_created_at`(잠금 계산), `idx_tb_user_login_history_user_id_created_at`(사용자별 조회)
- 보관: 1년 이상. 오래된 행 정리는 예약 작업(ShedLock) 도입 때 함께 — 이번 범위 밖

### `tb_password_setup_token` (새 테이블)

| 컬럼                       | 타입                  | 뜻                                                              |
| -------------------------- | --------------------- | --------------------------------------------------------------- |
| `password_setup_token_id`  | bigserial PK          |                                                                 |
| `user_id`                  | bigint FK → `tb_user` |                                                                 |
| `token_hash`               | varchar(64) UK        | 토큰 SHA-256 (원문은 메일 링크에만)                             |
| `expires_at`               | timestamptz           | 발급 + 1시간                                                    |
| `used_yn`                  | char(1) DEFAULT 'N'   | 사용하면 Y. 새로 발급하면 그 사용자의 이전 미사용 토큰은 모두 Y |
| `created_at`, `updated_at` |                       |                                                                 |

## 2-1. 추가 보안 항목 (사용자 승인 2026-12-16, V4 마이그레이션 · Task 2)

| #   | 항목 | 내용 |
| --- | ---- | ---- |
| A1  | 계정 정지 | `tb_user.user_status` varchar(20) NOT NULL DEFAULT 'ACTIVE' + CHECK(`ACTIVE`·`SUSPENDED`). 운영자 API `POST /api/admin/users/{userId}/suspend`·`/activate`(사장님만 대상, 운영자 자신은 불가). 정지하면 그 사용자의 Refresh 토큰 전부 폐기. 로그인은 **비밀번호가 맞을 때만** `ACCOUNT_SUSPENDED`(403)를 돌려준다(틀리면 일반 실패 — 계정 상태 노출 방지, 시안 O1-3). 간편 로그인 손님도 정지되면 로그인 거부 |
| A2  | Access 토큰 즉시 무효화 | `tb_user.credentials_changed_at`(비밀번호 변경·설정·정지 때 갱신)을 두고, JWT 필터가 토큰 발급 시각(`iat`)이 이 값보다 이르면 인증하지 않는다(401 → 재발급도 폐기돼 다시 로그인). 요청마다 사용자 PK로 이 컬럼 하나만 조회한다. 성능 문제가 측정되면 짧은 캐시를 검토 |
| A3  | 최근 비밀번호 재사용 금지 | `tb_user_password_history`(`password_history_id`, `user_id` FK, `user_password` BCrypt, `created_at`). 변경·설정 시 현재 + 최근 3개와 같으면 `PASSWORD_REUSED`(400) |
| A4  | 흔한 비밀번호·개인정보 포함 금지 | 흔한 비밀번호 목록(리소스 파일, 수백 개, 대소문자 무시) + 이메일 `@` 앞부분(4자 이상)이 포함되면 `PASSWORD_POLICY_VIOLATION`. 규칙 체크 목록에 "쉽게 추측할 수 있는 비밀번호가 아니에요" 항목 추가 |

## 3. API

| 메서드·경로                                           | 권한   | 내용                                                                                                                                                         |
| ----------------------------------------------------- | ------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `POST /api/auth/login`                                | 모두   | 잠금 검사 → 비밀번호 비교 → 이력 기록. 응답에 `passwordChangeReason`(`EXPIRED`·`INITIAL`·null) 추가. 실패 응답에 `failureCount`·`lockedUntil`(D2)            |
| `POST /api/auth/password`                             | 로그인 | `{ currentPassword, newPassword }` → 규칙 검사(S4) → 변경 → `password_changed_at` 갱신, 필수 해제, **그 사용자의 다른 Refresh 토큰 전부 폐기**, 새 토큰 발급 |
| `GET /api/auth/password-setup/{token}`                | 모두   | 링크 유효 여부·사용자 이름(마스킹 없이 본인 확인용 "테스트 사장님"). 만료·사용됨이면 `INVALID_SETUP_TOKEN`                                                   |
| `POST /api/auth/password-setup`                       | 모두   | `{ token, newPassword }` → 규칙 검사 → 비밀번호 설정, 토큰 사용 처리. 로그인시키지 않고 로그인 화면으로                                                      |
| `POST /api/admin/owners`                              | ADMIN  | `{ email, userName }` (password 제거) → 계정 생성 + 설정 링크 메일                                                                                           |
| `POST /api/admin/owners/{userId}/password-setup-link` | ADMIN  | 설정 링크 재발송(비밀번호 재설정)                                                                                                                            |

새 오류 코드: `LOGIN_LOCKED`(423), `PASSWORD_CHANGE_REQUIRED`(403), `PASSWORD_POLICY_VIOLATION`(400), `PASSWORD_SAME_AS_CURRENT`(400), `INVALID_SETUP_TOKEN`(400)

## 4. 메일

- `spring-boot-starter-mail`, Gmail SMTP `smtp.gmail.com:587` STARTTLS. 보내는 계정 `dohwanm@gmail.com`(사용자 GitHub 계정 메일, 커밋 기록에 이미 공개)을 yml(`spring.mail.username`, `app.mail.from`, 표시 이름 "Delivery")에, 앱 비밀번호만 `MAIL_PASSWORD` 환경 변수(사용자가 `.env`·`.env.example`에 추가 완료).
- 제목 "[Delivery] 사장님 계정 비밀번호를 설정해 주세요", 본문: 이름, 설정 버튼(링크), 1시간 유효, 본인이 요청하지 않았으면 무시. HTML + 텍스트 대체본.
- 메일 템플릿은 DB에서 읽는다(아래 V5). 운영자 편집 화면은 5단계.

### V5 마이그레이션 (Task 3, 사용자 승인 2026-12-16)

| 테이블 | 컬럼 |
| ------ | ---- |
| `tb_mail_template` | `template_code`(PK, 예 `OWNER_PASSWORD_SETUP`), `template_name`, `subject`, `body_html`, `body_text`, `use_yn`, `created_at`, `updated_at`. 치환 변수 `{userName}`·`{setupUrl}`·`{expiresAt}`. 첫 행은 마이그레이션 초기 데이터 |
| `tb_mail_send_history` | `mail_send_history_id`(PK), `template_code`(FK), `user_id`(FK), `recipient_email_enc`(AES, ADR 0010), `success_yn`, `failure_reason`, `sent_at`, `created_at`. **링크·토큰은 저장하지 않는다** |

- 발송 코드는 템플릿을 DB에서 읽어 치환한다(코드에 제목·본문을 두지 않는다). 운영자 화면(5단계)에서 템플릿 수정·미리보기·테스트 발송, 발송 이력 조회·재발송을 붙인다.
- 링크 주소의 화면 도메인은 프로파일 yml `app.frontend-base-url`(local `http://localhost:3000`).
- 발송 실패는 등록 자체를 실패시키지 않는다 — 계정은 만들어지고 응답에 "메일 발송 실패, 재발송 필요"를 알린다(운영자가 재발송 API 사용).

## 5. 화면·시안 (시안 캔버스 사장님 페이지에 추가)

| 시안                                                | 경로                                 | 내용                                                                                                     |
| --------------------------------------------------- | ------------------------------------ | -------------------------------------------------------------------------------------------------------- |
| `OwnerLoginLocked` · `OwnerMobileLoginLocked`       | `/owner/login`, `/admin/login`       | 로그인 카드의 잠금 상태: 비밀번호 칸 아래 오류 문구 대신 경고 상자(잠금 해제 시각), 로그인 버튼 비활성   |
| `OwnerPasswordChange` · `OwnerMobilePasswordChange` | `/owner/password`, `/admin/password` | 사유 안내(90일 경과 / 첫 로그인), 현재·새·새 확인 입력, 규칙 체크 목록(실시간), 변경 버튼, 로그아웃 링크 |
| `OwnerPasswordSetup` · `OwnerMobilePasswordSetup` | `/owner/password/setup?token=…` | "OOO님, 비밀번호를 정해 주세요", 새·확인 입력, 규칙 체크 목록, 링크 유효 시각(1시간) |
| `OwnerPasswordSetupExpired` · `OwnerMobilePasswordSetupExpired` | 같은 경로 | 링크 만료·사용됨·잘못됨: "링크가 만료됐어요" + 운영자 요청 안내 + 로그인 화면으로 |
| `OwnerPasswordChangeDone` · `OwnerMobilePasswordChangeDone` | `/owner/password` 완료 | "비밀번호를 바꿨어요" + 다른 기기 로그아웃 안내 + 계속하기(사장님 첫 화면) |
| `OwnerPasswordSetupDone` · `OwnerMobilePasswordSetupDone` | `/owner/password/setup` 완료 | "비밀번호를 정했어요" + 로그인하러 가기 |
| `OwnerLoginSuspended` · `OwnerMobileLoginSuspended` | `/owner/login`, `/admin/login` | 비밀번호가 맞았지만 정지된 계정: "이용이 정지된 계정이에요" + 운영자 문의 |

- 운영자 화면은 시안이 없으므로 사장님과 같은 카드 배치(캔버스 운영자 규칙).
- 카드·입력칸·버튼은 `OwnerLogin` 규격 그대로(400px 카드, 52px 입력, 56px 버튼).

## 6. 작업 순서 (브랜치 `feat/login-security`)

| Task | 담당   | 내용                                                                                                                                            |
| ---- | ------ | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| 0    | Opus   | 시안 6장 + 이 계획서 확정                                                                                                                       |
| 1    | Sonnet | V3 마이그레이션, 비밀번호 규칙 검사기(+단위 테스트), 로그인 이력·잠금(D1) + 통합 테스트(5회 실패 → 잠금, 30분 뒤 해제, 없는 이메일도 같은 응답) |
| 2    | Sonnet | V4 마이그레이션 + 비밀번호 변경 API + 변경 강제 필터(D3) + 운영자 초기 비밀번호 필수 변경 + 90일 만료 + A1~A4(계정 정지, Access 토큰 즉시 무효화, 재사용 금지, 흔한 비밀번호·이메일 포함 금지) |
| 3    | Sonnet | V5 마이그레이션(메일 템플릿·발송 이력) + 설정 토큰 + 사장님 등록 API 변경(D4) + 메일 발송(D5) — 로컬 샘플 사장님 초기화는 비밀번호를 직접 넣는 내부 메서드로 |
| 4    | Sonnet | 프론트: 로그인 실패·잠금 문구, `/owner                                                                                                          | admin/password`, `/owner/password/setup`, 로그인 후 변경 필요 시 이동 |
| 5    | Opus   | ADR 0020, `docs/api/auth.md`, `docs/db/schema.md`, `backend.md` 인증 규칙. 시안 대조(390·1024·1280), 브라우저 확인, PR                          |

메일 실제 발송 확인은 사용자가 앱 비밀번호를 `.env`에 넣은 뒤.
