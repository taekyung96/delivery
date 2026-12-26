# DB 스키마

- 기준 마이그레이션: `V1__init_schema.sql`(초기 스키마) + `V2__rename_to_naming_standard.sql`(명명 규칙 정리, ADR 0019) + `V3`~`V6`(로그인 보안·메일, ADR 0020) + `V7`(사장님 1명당 가게 1개) + `V8`(메뉴 설명) + `V9`(멱등 키, ADR 0021) + `V10`(주문 접수, ADR 0023) + `V11`(가게 분류 여러 개, ADR 0024) + `V14`(조회용 인덱스: `tb_user_login_history.created_at`, `tb_order.created_at`, `tb_order (store_id, paid_at)`) + `V15`(로그인 실패 사유에 `SUSPENDED` 추가, 컬럼 설명만 변경) + `V16`(메뉴 카테고리·순서, ADR 0027) + `V17`(대표 메뉴 표시 `tb_menu.signature_yn`, ADR 0028) + `V18`(메뉴 옵션·주문 옵션, ADR 0030) + `V19`(시스템 설정·운영자 작업 기록, ADR 0031) + `V20`(공지·이벤트, ADR 0032) + `V21`(운영자 2차 인증, ADR 0033) + `V22`(공지 첨부·읽음, ADR 0034) + `V23`(자동 로그아웃·90일 적용 시점, ADR 0035) + `V24`(운영자 권한·메뉴, ADR 0037) + `V25`(멱등 키 본문 해시) + `V26`(결제 승인, ADR 0039) + `V27`(손님 취소 사유 `tb_order.cancel_reason_memo`, ADR 0040) + `V28`(환불 실패 기록, ADR 0041) + `V29`(손님 배송지, ADR 0042) + `V30`(손님 리뷰, ADR 0043) + `V31`(운영자 접속 IP 제한, ADR 0045) + `V32`(손님 탈퇴, ADR 0047). 위치 `backend/src/main/resources/db/migration/`
- 컬럼 상세는 DB 코멘트(`COMMENT ON`)가 원본이다. 이 문서는 전체 구조를 보는 용도다.
- 스키마를 바꾸는 마이그레이션을 추가하면 이 문서의 표·ERD도 같이 고친다.
- 이름 규칙은 `.claude/rules/db.md`와 ADR 0019를 따른다 (`tb_` 접두어, 풀네임 컬럼, `{테이블}_id` 기본키, `_yn` 여부, `_at` 일시).

## 테이블 35개

| 테이블                 | 역할                                  | 주요 제약                                                                                                          |
| ---------------------- | ------------------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| `tb_attach_file_group` | 첨부파일 묶음                         | `public_yn` CHECK (`N`이면 `/api/files`로 볼 수 없음)                                                              |
| `tb_attach_file`       | 첨부파일 1건                          | FK → `tb_attach_file_group`, UK `stored_name`, `use_yn` CHECK                                                      |
| `tb_user`              | 사용자 (역할 3종: 손님·사장님·운영자) | UK `user_email_hash` (NULL 여러 건 허용), `user_status` CHECK(`ACTIVE`·`SUSPENDED`·`WITHDRAWN`), `withdrawn_at`은 탈퇴한 회원만 값이 있음(CHECK). 로그인 보안 컬럼은 아래 표 |
| `tb_social_account`    | 간편 로그인 연결                      | FK → `tb_user`, UK (`provider`, `provider_user_id`)                                                                |
| `tb_user_address`      | 손님 배송지 (회원당 10곳, ADR 0042)   | FK → `tb_user`, `default_yn` CHECK, 기본은 회원당 1개(부분 UK `tb_user_address_default_uk`). 주소·상세·연락처 암호화 |
| `tb_refresh_token`     | Refresh 토큰 해시                     | FK → `tb_user`, UK `token_hash`, `revoked_yn`·`password_expired_yn` CHECK. `last_active_at`(마지막 사용, 재발급해도 유지) |
| `tb_user_login_history` | 로그인 시도 이력 (잠금 계산 기준)    | FK → `tb_user`(알 수 없는 이메일이면 NULL), `login_type`·`success_yn` CHECK. `updated_at` 없음(행을 고치지 않음)   |
| `tb_password_setup_token` | 비밀번호 설정 링크 토큰 해시 (1시간, 1회용) | FK → `tb_user`, UK `token_hash`, `used_yn` CHECK                                                         |
| `tb_user_password_history` | 지난 비밀번호 해시 (최근 3개 재사용 금지) | FK → `tb_user`. `updated_at` 없음                                                                          |
| `tb_mail_template`     | 메일 제목·본문 템플릿                 | PK `template_code`(자연키), `use_yn` CHECK(N이면 삭제한 템플릿), `template_type` CHECK(`SYSTEM`·`CAMPAIGN`), `version`(운영자 동시 수정 방지). 초기 행 `OWNER_PASSWORD_SETUP`                                         |
| `tb_mail_send_history` | 메일 발송 결과                        | FK → `tb_mail_template`·`tb_user`·`tb_mail_campaign`(모두 NULL 가능), 받는 주소는 `recipient_email_enc`(암호화). 링크·토큰은 저장 안 함. 테스트 발송은 `test_yn=Y`, 기간 조회 인덱스 `sent_at`. `updated_at` 없음 |
| `tb_mail_template_variable` | 캠페인용 템플릿의 치환문자 | PK (`template_code`, `variable_key`), UK (`template_code`, `variable_label`), `required_yn` CHECK |
| `tb_mail_campaign` | 메일 캠페인(템플릿 내용 사본) | FK → `tb_mail_template`·`tb_user`, `campaign_status` CHECK(`DRAFT`·`SENDING`·`DONE`), `version`. 공통 값·파일 이름은 암호화 |
| `tb_mail_campaign_recipient` | 캠페인 받는 사람(발송 대기열) | FK → `tb_mail_campaign`·`tb_user`, 주소·치환 값 암호화, 제외 줄 빼고 (캠페인, 이메일 해시) 유일 |
| `tb_idempotency_key`   | 처리한 멱등 키 (이중 저장 방지, ADR 0021) | UK (`user_id`, `idempotency_key`), FK → `tb_user`, `completed_yn` CHECK. 실패한 요청의 행은 지운다. 응답은 `response_body_enc`에 암호화하고 24시간 지난 행은 매일 지운다 (ADR 0049) |
| `tb_code_group`        | 표시용 코드 그룹                      | `use_yn` CHECK                                                                                                     |
| `tb_code`              | 표시용 코드 값                        | PK (`group_code`, `code`), FK → `tb_code_group`                                                                    |
| `tb_store`             | 가게                                  | FK·UK → `tb_user`(`owner_user_id`, 사장님 1명당 1개), FK → `tb_attach_file_group`, 금액 ≥ 0, `open_yn`·`use_yn` CHECK           |
| `tb_store_category`    | 가게가 고른 분류 (1~3개, ADR 0024)     | PK (`store_id`, `category_code`), FK → `tb_store` |
| `tb_menu_category`     | 메뉴 카테고리 (가게당 최대 20개)       | FK → `tb_store`, UK (`store_id`, `menu_category_name`). `sort_order` 표시 순서 |
| `tb_menu`              | 메뉴 (`menu_description` 선택 설명)   | FK → `tb_store`·`tb_attach_file_group`·`tb_menu_category`(NULL = 분류 없음), 가격 ≥ 0, `sold_out_yn`·`signature_yn`(대표 메뉴)·`use_yn` CHECK, `sort_order` |
| `tb_menu_option_group` | 메뉴 옵션 그룹 (메뉴당 최대 10개)      | FK → `tb_menu`, `required_yn` CHECK, `max_select_count` ≥ 1, `sort_order`. 이름 중복은 서비스가 확인 |
| `tb_menu_option`       | 옵션 선택지 (그룹당 1~30개)           | FK → `tb_menu_option_group`, `extra_amount` ≥ 0, `sold_out_yn` CHECK, `sort_order` |
| `tb_order`             | 주문                                  | UK `order_no`, FK → `tb_user`·`tb_store`, 총액 = 메뉴 금액 + 배달팁. 취소 주체 `canceled_by`로 사유 코드 그룹 결정. 결제·수락·완료 시각과 조리 예상 시간, 테스트 주문 표시 `test_order_yn`(V10). 손님이 탈퇴하면 주소·연락처·요청 사항은 NULL(V32) |
| `tb_order_item`        | 주문 메뉴 (주문 시점 이름·가격)       | FK → `tb_order`·`tb_menu`, 수량 ≥ 1. `unit_price`는 옵션 추가 금액을 더한 1개 가격                                                                                |
| `tb_order_item_option` | 주문 메뉴의 옵션 (주문 시점 복사본)   | FK → `tb_order_item`, `extra_amount` ≥ 0. 메뉴 옵션 테이블은 참조하지 않는다 |
| `tb_payment`           | 결제 승인 결과                        | UK `order_id`(주문당 결제 1건), UK `payment_key`, FK → `tb_order`                                                  |
| `tb_review`            | 손님 리뷰 (ADR 0043)                  | UK `order_id`(주문당 1개), FK → `tb_order`·`tb_store`·`tb_user`, `rating` 1~5 CHECK, 지우면 `use_yn='N'`·내용 NULL. 부분 인덱스 `store_id`·`user_id`(`use_yn='Y'`) |
| `tb_system_setting`    | 운영자가 바꾸는 설정 (ADR 0031)       | PK `setting_key`(자연키), FK → `tb_user`(`updated_by_user_id`, 처음 값이면 NULL). 비밀값은 두지 않는다. 초기 행 `MAIL_DAILY_LIMIT`·`ADMIN_OTP_ENABLED`(`N`)·`ADMIN_IDLE_MINUTES`(60)·`ADMIN_IP_RESTRICTED`(`N`) |
| `tb_admin_allowed_ip`  | 운영자 접속 허용 IP (ADR 0045)        | UK `allowed_ip`(IP 하나 또는 대역), FK → `tb_user`(`created_by_user_id`) |
| `tb_user_otp`          | 인증 앱 연결 (ADR 0033)               | PK·FK `user_id`. `otp_secret_enc`(연결 전 NULL)·`pending_secret_enc`(연결 중) 암호화, `last_used_step`, `registered_at` |
| `tb_user_otp_recovery_code` | 2차 인증 복구 코드 해시 (10개, 1회용) | FK → `tb_user`, UK (`user_id`, `recovery_code_hash`), `used_yn` CHECK |
| `tb_admin_audit_log`   | 운영자 작업 기록 (추가 전용)          | FK → `tb_user`(`admin_user_id`), 인덱스 `created_at`. `updated_at` 없음 |
| `tb_owner_download_log` | 사장님 엑셀 다운로드 기록 (추가 전용, ADR 0048) | FK → `tb_user`(`owner_user_id`), `download_type`·`row_count` CHECK. `updated_at` 없음, 1년 보관 |
| `tb_notice`            | 공지·이벤트 (ADR 0032)                | FK → `tb_user`(`created_by_user_id`)·`tb_attach_file_group`(NULL 가능), `notice_type`·`notice_audience`·`popup_yn`·`important_yn`·`use_yn` CHECK, `ends_at > starts_at`, `version`, 인덱스 `starts_at`. `attach_file_group_id`(첨부파일 묶음, NULL 가능) |
| `tb_notice_read`       | 공지 읽음 (추가 전용, ADR 0034)       | PK `(notice_id, user_id)`, FK → `tb_notice`·`tb_user`, 인덱스 `user_id`. `updated_at` 없음 |
| `tb_admin_menu_group`  | 운영자 메뉴 묶음 (ADR 0037)           | PK `menu_group_code`(자연키) |
| `tb_admin_menu`        | 운영자 메뉴                           | PK `menu_code`(자연키), FK → `tb_admin_menu_group`, `use_yn`·`master_only_yn` CHECK, `STAFF`·`SETTING`·`IP_ACCESS`는 숨길 수 없음 |
| `tb_admin_role`        | 운영자 권한                           | UK `role_name`, `role_level` 1~5, `master_yn`(레벨 1과 같음), 마스터는 하나(부분 유니크 인덱스) |
| `tb_admin_role_menu`   | 권한이 쓰는 메뉴                      | PK (`admin_role_id`, `menu_code`), FK → `tb_admin_role`·`tb_admin_menu` |
| `tb_shedlock`          | 예약 작업 잠금 (ShedLock 라이브러리)  | PK `name`                                                                                                          |

## 공통 규칙

- PK는 `bigserial`(자동 증가 정수), 이름은 `{테이블}_id`(`tb_store.store_id`). JPA는 `GenerationType.IDENTITY`로 매핑한다.
- 모든 테이블에 `created_at`·`updated_at`(`timestamptz NOT NULL DEFAULT now()`). `updated_at` 갱신은 DB 트리거가 아니라 JPA(`@UpdateTimestamp`)가 맡는다.
    - **예외:** `tb_shedlock`은 라이브러리가 컬럼을 정해 둔 테이블이라 공통 컬럼을 넣지 않는다. 쌓기만 하고 고치지 않는 이력 테이블(`tb_user_login_history`, `tb_user_password_history`, `tb_mail_send_history`, `tb_admin_audit_log`, `tb_owner_download_log`)은 `created_at`만 둔다. `tb_notice_read`는 `read_at`만 둔다.
- 동시 변경 가능성이 있는 `tb_order`·`tb_payment`에는 `version bigint NOT NULL DEFAULT 0`(JPA `@Version` 낙관적 락용)을 둔다.
- FK는 모두 `ON DELETE` 기본값(NO ACTION). 연쇄 삭제는 쓰지 않는다. 삭제는 `use_yn`·상태값으로 처리한다. `tb_store`·`tb_menu`는 주문 이력이 참조하므로 행을 지우지 않고 `use_yn`을 `N`으로 바꿔 숨긴다. `tb_menu_category`는 이력이 필요 없어 행을 지운다(참조하던 메뉴의 값은 먼저 비운다). `tb_menu_option_group`·`tb_menu_option`도 행을 지운다(주문에는 복사본이 남는다).
- 여부 컬럼은 모두 `_yn`(`char(1)`, `Y`/`N`, CHECK). Java는 `boolean` + Hibernate `YesNoConverter`로 매핑한다.
- PostgreSQL은 FK 컬럼에 인덱스를 자동으로 만들지 않는다. 조회에 쓰는 FK 컬럼에 `idx_테이블_컬럼` 인덱스를 만든다(`idx_tb_order_user_id`). UK가 이미 있는 컬럼(`tb_payment.order_id`)은 UK 인덱스로 대신한다.
- `tb_store_category.category_code`, `tb_order.cancel_reason_code`는 `tb_code`를 FK로 참조하지 않는다. `tb_code`의 PK가 (`group_code`, `code`) 두 컬럼이라 그룹을 함께 저장해야 하는데, 취소 사유는 `CANCEL_REASON`·`REJECT_REASON` 두 그룹을 오간다. `tb_order.canceled_by`(`CUSTOMER`|`OWNER`|`SYSTEM`)가 어느 그룹인지를 정한다 — `CUSTOMER`(손님 취소)는 `CANCEL_REASON`, `OWNER`(가게 거절)는 `REJECT_REASON`, `SYSTEM`(결제 대기 만료 등)은 사유 코드 없이 취소된다. 값 검증은 서비스에서 한다.
- 개인정보 컬럼(`~_enc`)은 `text`, 검색용 해시(`~_hash`)는 `varchar(64)`. 코멘트에 "AES-256-GCM 암호화" / "검색용 HMAC-SHA256"을 적는다 (db.md).

- V24가 더한 컬럼: `tb_user.admin_role_id`(FK → `tb_admin_role`, 운영자만 값이 있음 — CHECK), `tb_admin_audit_log.target_user_id`(대상이 운영자인 기록을 볼 수 있는 범위로 거름). 메일 템플릿 `ADMIN_PASSWORD_SETUP`.

## 로그인 보안 (ADR 0020)

| 위치 | 컬럼·값 | 뜻 |
| ---- | ------- | -- |
| `tb_user` | `last_login_at` | 마지막 로그인 성공 일시 |
| `tb_user` | `password_changed_at` | 비밀번호를 마지막으로 정한 일시 — 90일 지나면 변경 강제 |
| `tb_user` | `password_change_required_yn` | 다음 로그인 때 변경 필수 (운영자 초기 비밀번호) |
| `tb_user` | `user_status` | `ACTIVE`·`SUSPENDED`(계정 정지)·`WITHDRAWN`(손님 탈퇴) |
| `tb_user` | `credentials_changed_at` | 비밀번호 변경·설정·정지 일시. 이보다 먼저 발급된 Access 토큰은 거부 |
| `tb_user_login_history` | `failure_reason` | `BAD_CREDENTIALS` · `OTP_MISMATCH`(2차 인증 코드 틀림, 비밀번호 실패와 합쳐 셈) · `LOCK_STARTED`(5번째 실패, 잠금 기준점) · `LOCKED`(잠금 중 시도) · `SOCIAL_ERROR` · `PASSWORD_CHANGE_MISMATCH`(변경 API에 현재 비밀번호 틀림) |

- 잠금 계산 인덱스: `idx_tb_user_login_history_user_email_hash_created_at`. 사용자별 조회: `idx_tb_user_login_history_user_id_created_at`.
- 매일 04:00에 1년 지난 로그인 이력·사장님 다운로드 기록, 만료된 토큰, 탈퇴한 회원의 5년 지난 주문·결제·리뷰를 지운다(ADR 0047, 0048).

## ERD

```mermaid
erDiagram
    tb_user ||--o{ tb_social_account : "간편 로그인"
    tb_user ||--o{ tb_user_address : "배송지"
    tb_user ||--o{ tb_refresh_token : "로그인 유지"
    tb_user |o--o{ tb_user_login_history : "로그인 시도"
    tb_user ||--o{ tb_password_setup_token : "설정 링크"
    tb_user ||--o{ tb_user_password_history : "지난 비밀번호"
    tb_user ||--o{ tb_mail_send_history : "받는 사람"
    tb_user |o--o{ tb_system_setting : "마지막 변경"
    tb_user ||--o{ tb_admin_allowed_ip : "추가한 운영자"
    tb_user ||--o| tb_user_otp : "인증 앱"
    tb_user ||--o{ tb_user_otp_recovery_code : "복구 코드"
    tb_user ||--o{ tb_admin_audit_log : "운영자 작업"
    tb_user ||--o{ tb_owner_download_log : "사장님 다운로드"
    tb_mail_template |o--o{ tb_mail_send_history : ""
    tb_mail_template ||--o{ tb_mail_template_variable : "치환문자"
    tb_mail_template ||--o{ tb_mail_campaign : "내용 복사"
    tb_mail_campaign ||--o{ tb_mail_campaign_recipient : "받는 사람"
    tb_mail_campaign |o--o{ tb_mail_send_history : ""
    tb_user ||--o{ tb_store : "사장님(owner_user_id)"
    tb_user ||--o{ tb_order : "손님"
    tb_store ||--o{ tb_store_category : "분류"
    tb_store ||--o{ tb_menu : ""
    tb_store ||--o{ tb_menu_category : ""
    tb_menu_category |o--o{ tb_menu : "분류"
    tb_store ||--o{ tb_order : ""
    tb_menu ||--o{ tb_menu_option_group : "옵션"
    tb_menu_option_group ||--|{ tb_menu_option : "선택지"
    tb_order ||--|{ tb_order_item : ""
    tb_admin_role |o--o{ tb_user : "운영자 권한"
    tb_admin_role ||--o{ tb_admin_role_menu : ""
    tb_admin_menu ||--o{ tb_admin_role_menu : ""
    tb_admin_menu_group ||--|{ tb_admin_menu : ""
    tb_order_item ||--o{ tb_order_item_option : "옵션 복사"
    tb_menu ||--o{ tb_order_item : "주문 시점 복사"
    tb_order ||--o| tb_payment : "주문당 1건"
    tb_order ||--o| tb_review : "주문당 1개"
    tb_store ||--o{ tb_review : ""
    tb_user ||--o{ tb_review : "작성"
    tb_attach_file_group ||--|{ tb_attach_file : ""
    tb_attach_file_group |o--o{ tb_store : "대표 사진"
    tb_attach_file_group |o--o{ tb_menu : "메뉴 사진"
    tb_code_group ||--|{ tb_code : ""
    tb_user ||--o{ tb_notice : "작성한 운영자"
    tb_attach_file_group |o--o{ tb_notice : "공지 사진"
    tb_attach_file_group |o--o{ tb_notice : "공지 첨부파일"
    tb_notice ||--o{ tb_notice_read : ""
    tb_user ||--o{ tb_notice_read : "읽은 회원"
```

## 이후 작업에서 챙길 것

- **Entity 작업**: `use_yn` 등 `_yn`(`char(1)`)은 `boolean` + `YesNoConverter`로 매핑하고 `ddl-auto: validate` 기동을 확인한다.
- **예약 작업(ShedLock)**: `tb_shedlock`은 `timestamp`(README 스키마)라 LockProvider에 `usingDbTime()`을 쓰고, 테이블 이름 `tb_shedlock`을 지정한다.
- **인덱스**: `tb_order (store_id, order_status)`는 V10에서 만들었다. 결제 대기 만료 작업 때 `(order_status, created_at)` 인덱스를 새 마이그레이션으로 검토한다.
- **테스트**: `SchemaMigrationTest`는 테이블 목록·코드 건수를 정확히 비교한다. 마이그레이션으로 테이블·코드를 추가하면 이 테스트도 함께 고친다.
