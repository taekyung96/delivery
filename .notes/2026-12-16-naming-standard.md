# DB 명명 규칙 정리 — `tb_` 접두어 + 풀네임 (B-1)

## 0. 결정 (사용자 선택 2026-12-16)

| #   | 결정        | 내용                                                                                                                                                                                                                    |
| --- | ----------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| N1  | 테이블      | `tb_` + 단수 snake_case (`tb_user`, `tb_order`). `user`·`order`가 SQL 예약어라 접두어가 이 문제도 막는다. 라이브러리 소유 `flyway_schema_history`는 제외                                                                |
| N2  | 컬럼 표기   | **풀네임 snake_case** (`user_name`, `min_order_amount`). 약어 쓰지 않음                                                                                                                                                 |
| N3  | 기본키      | 대리키는 `테이블명(접두어 뺀)_id` — `tb_store.store_id`. 코드 테이블처럼 자연키를 쓰는 테이블은 그대로(`group_code`, `code`)                                                                                            |
| N4  | 외래키      | 참조하는 기본키와 같은 이름(`user_id`). 같은 테이블을 다른 역할로 참조하면 역할을 앞에 붙인다(`owner_user_id`, `image_attach_file_group_id`)                                                                            |
| N5  | 회원        | 테이블 `tb_user`, 컬럼 `user_*`. Java 패키지·클래스도 `member` → `user` (`UserEntity`, `UserRole`, `UserService`)                                                                                                       |
| N6  | 참·거짓     | `_yn` char(1) `Y`/`N` (`open_yn`, `sold_out_yn`, `revoked_yn`). Java는 `boolean` + Hibernate `YesNoConverter`                                                                                                           |
| N7  | 일시·날짜   | 일시 `_at` (timestamptz) — `created_at`, `updated_at`, `expires_at`, `canceled_at`, `approved_at`. 날짜만이면 `_date`                                                                                                   |
| N8  | 이름        | 단독 `name` 금지, `{대상}_name` (`store_name`, `menu_name`, `user_name`)                                                                                                                                                |
| N9  | 값 종류     | 금액 `_amount`(bigint, 원), 코드 테이블 값 `_code`, Java enum 상태 `_status`, 암호화 `_enc`, 해시 `_hash`                                                                                                               |
| N10 | 적용 방법   | **V2 마이그레이션**(`ALTER … RENAME`). V1은 적용·커밋돼 훅이 수정을 막고, 이력이 남는다. 로컬 DB 초기화 불필요                                                                                                          |
| N11 | Java·API    | Entity 필드·Vo·API JSON은 컬럼의 camelCase (`userName`, `minOrderAmount`)                                                                                                                                               |
| N12 | 로그인 보안 | 다음 PR(V3)로 분리: 5회 연속 실패 → 30분 잠금, 비밀번호 90일 변경 주기, 최초 로그인 시 변경, 3종 8자 또는 2종 10자, 로그인 이력·마지막 로그인 일시, 계정 생성 시 비밀번호 설정 링크 메일(Gmail SMTP). 2단계 인증은 보류 |

## 1. 이름 변경표

### 회원·인증

| 지금                                                            | 바꿀 이름                                                                                 |
| --------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| `member`                                                        | `tb_user`                                                                                 |
| `id`, `email_enc`, `email_hash`, `password`, `nickname`, `role` | `user_id`, `user_email_enc`, `user_email_hash`, `user_password`, `user_name`, `user_role` |
| `social_account`                                                | `tb_social_account`                                                                       |
| `id`, `member_id`, `provider`, `provider_user_id`               | `social_account_id`, `user_id`, `provider`, `provider_user_id`                            |
| `refresh_token`                                                 | `tb_refresh_token`                                                                        |
| `id`, `member_id`, `token_hash`, `expires_at`, `is_revoked`     | `refresh_token_id`, `user_id`, `token_hash`, `expires_at`, `revoked_yn`                   |

### 공통코드·첨부파일

| 지금                  | 바꿀 이름                                                                          |
| --------------------- | ---------------------------------------------------------------------------------- |
| `code_group`          | `tb_code_group` (컬럼 그대로: `group_code`, `group_name`, `use_yn`)                |
| `code`                | `tb_code` (컬럼 그대로: `group_code`, `code`, `code_name`, `sort_order`, `use_yn`) |
| `attach_file_group`   | `tb_attach_file_group`                                                             |
| `id`                  | `attach_file_group_id`                                                             |
| `attach_file`         | `tb_attach_file`                                                                   |
| `id`, `file_group_id` | `attach_file_id`, `attach_file_group_id` (나머지 컬럼 그대로)                      |

### 가게·메뉴·주문·결제

| 지금                                                        | 바꿀 이름                                                                                          |
| ----------------------------------------------------------- | -------------------------------------------------------------------------------------------------- |
| `store`                                                     | `tb_store`                                                                                         |
| `id`, `owner_id`, `name`, `is_open`, `image_file_group_id`  | `store_id`, `owner_user_id`, `store_name`, `open_yn`, `image_attach_file_group_id` (나머지 그대로) |
| `menu`                                                      | `tb_menu`                                                                                          |
| `id`, `name`, `price`, `is_sold_out`, `image_file_group_id` | `menu_id`, `menu_name`, `menu_price`, `sold_out_yn`, `image_attach_file_group_id` (나머지 그대로)  |
| `customer_order`                                            | `tb_order`                                                                                         |
| `id`, `member_id`, `status`                                 | `order_id`, `user_id`, `order_status` (나머지 그대로)                                              |
| `order_item`                                                | `tb_order_item`                                                                                    |
| `id`                                                        | `order_item_id` (나머지 그대로)                                                                    |
| `payment`                                                   | `tb_payment`                                                                                       |
| `id`, `amount`, `status`                                    | `payment_id`, `payment_amount`, `payment_status` (나머지 그대로)                                   |

### 공통·라이브러리

| 지금                       | 처리                                                                                                                               |
| -------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| `created_at`, `updated_at` | 그대로                                                                                                                             |
| `shedlock`                 | `tb_shedlock`. 컬럼(`name`, `lock_until`, `locked_at`, `locked_by`)은 ShedLock이 정한 이름이라 그대로, 테이블 이름만 설정으로 지정 |
| `flyway_schema_history`    | 그대로 (Flyway 소유)                                                                                                               |

### 제약조건·인덱스·시퀀스

- `db.md` 규칙 `테이블명_컬럼명_제약조건`을 새 이름으로: `tb_user_pk`, `tb_user_user_email_hash_uk`, `tb_social_account_user_id_fk`, `idx_tb_order_user_id` …
- `bigserial` 시퀀스도 새 이름으로 (`member_id_seq` → `tb_user_user_id_seq`).
- `COMMENT ON`은 이름이 바뀌어도 따라간다. 내용에 옛 테이블·컬럼 이름이 적힌 것만 고친다 (예: "customer_order.delivery_fee로 복사").
- boolean → `_yn` 변환: `ALTER COLUMN … TYPE char(1) USING CASE WHEN … THEN 'Y' ELSE 'N' END` + `CHECK (… IN ('Y','N'))` + 기본값 다시 지정.

## 2. 작업 순서 (한 PR, 브랜치 `refactor/naming-standard`)

### Task 1. 마이그레이션·Entity (백엔드)

- `V2__rename_to_naming_standard.sql`: 위 변경표 전부 + boolean → `_yn` 변환 + 제약·인덱스·시퀀스 이름 + 옛 이름이 적힌 COMMENT
- `member` 패키지 → `user` (`UserEntity`, `UserRole`, `UserRepository`, `UserService`/`Impl`, `SocialAccountEntity`·`SocialProvider`도 `user` 패키지로), `auth` 쪽 참조 수정
- `RefreshTokenEntity.revoked` → `revokedYn` 컬럼 매핑(`YesNoConverter`), JPQL 수정
- `SchemaMigrationTest`: 새 테이블·컬럼 이름, `tb_` 접두어, `_yn` 컬럼 타입 검사
- ShedLock 의존성은 아직 없으므로 테이블 이름만 바꾸고, `backend.md`에 "LockProvider에 `tb_shedlock` 지정" 한 줄

### Task 2. API·프론트

- 응답·요청 필드: `nickname` → `userName`, `memberId` → `userId` (`/api/auth/*`, `/api/admin/owners`)
- 프론트 `types/auth.ts`(`AuthMember` → `AuthUser`), 사이드바·계정 표시, `useAuth`
- 네이버 간편 로그인: `OAuthUserInfo` 네이버 → `response.name` (사용자: 네이버 콘솔 제공 정보 "이름" 필수)

### Task 3. 문서·규칙

- ADR 0019 "DB 명명 규칙" (0005·0010·0016·0018에 나오는 옛 테이블·컬럼 이름은 새 이름 기준으로 읽는다는 한 줄)
- `.claude/rules/db.md`: N1~N9를 규칙으로
- `docs/db/schema.md`, `docs/api/auth.md`, `backend.md` 예시 이름

### Task 4. 확인 (Opus)

- `./gradlew build`, `./gradlew integrationTest`, `npm run lint && npm run build`
- 로컬 DB에 V2 적용 후 기존 데이터(운영자·사장님·손님 3명·간편 로그인 연결) 유지 확인
- 브라우저: 사장님 이메일 로그인, 카카오 간편 로그인, `/api/auth/me` 응답의 `userName`
