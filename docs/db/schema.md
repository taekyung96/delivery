# DB 스키마

- 기준 마이그레이션: `V1__init_schema.sql`(초기 스키마) + `V2__rename_to_naming_standard.sql`(명명 규칙 정리, ADR 0019). 위치 `backend/src/main/resources/db/migration/`
- 컬럼 상세는 DB 코멘트(`COMMENT ON`)가 원본이다. 이 문서는 전체 구조를 보는 용도다.
- 스키마를 바꾸는 마이그레이션을 추가하면 이 문서의 표·ERD도 같이 고친다.
- 이름 규칙은 `.claude/rules/db.md`와 ADR 0019를 따른다 (`tb_` 접두어, 풀네임 컬럼, `{테이블}_id` 기본키, `_yn` 여부, `_at` 일시).

## 테이블 13개

| 테이블                 | 역할                                  | 주요 제약                                                                                                          |
| ---------------------- | ------------------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| `tb_attach_file_group` | 첨부파일 묶음                         | —                                                                                                                  |
| `tb_attach_file`       | 첨부파일 1건                          | FK → `tb_attach_file_group`, UK `stored_name`, `use_yn` CHECK                                                      |
| `tb_user`              | 사용자 (역할 3종: 손님·사장님·운영자) | UK `user_email_hash` (NULL 여러 건 허용)                                                                           |
| `tb_social_account`    | 간편 로그인 연결                      | FK → `tb_user`, UK (`provider`, `provider_user_id`)                                                                |
| `tb_refresh_token`     | Refresh 토큰 해시                     | FK → `tb_user`, UK `token_hash`, `revoked_yn` CHECK                                                                |
| `tb_code_group`        | 표시용 코드 그룹                      | `use_yn` CHECK                                                                                                     |
| `tb_code`              | 표시용 코드 값                        | PK (`group_code`, `code`), FK → `tb_code_group`                                                                    |
| `tb_store`             | 가게                                  | FK → `tb_user`(`owner_user_id`, 사장님), FK → `tb_attach_file_group`, 금액 ≥ 0, `open_yn`·`use_yn` CHECK           |
| `tb_menu`              | 메뉴                                  | FK → `tb_store`, FK → `tb_attach_file_group`, 가격 ≥ 0, `sold_out_yn`·`use_yn` CHECK                               |
| `tb_order`             | 주문                                  | UK `order_no`, FK → `tb_user`·`tb_store`, 총액 = 메뉴 금액 + 배달팁. 취소 주체 `canceled_by`로 사유 코드 그룹 결정 |
| `tb_order_item`        | 주문 메뉴 (주문 시점 이름·가격)       | FK → `tb_order`·`tb_menu`, 수량 ≥ 1                                                                                |
| `tb_payment`           | 결제 승인 결과                        | UK `order_id`(주문당 결제 1건), UK `payment_key`, FK → `tb_order`                                                  |
| `tb_shedlock`          | 예약 작업 잠금 (ShedLock 라이브러리)  | PK `name`                                                                                                          |

## 공통 규칙

- PK는 `bigserial`(자동 증가 정수), 이름은 `{테이블}_id`(`tb_store.store_id`). JPA는 `GenerationType.IDENTITY`로 매핑한다.
- 모든 테이블에 `created_at`·`updated_at`(`timestamptz NOT NULL DEFAULT now()`). `updated_at` 갱신은 DB 트리거가 아니라 JPA(`@UpdateTimestamp`)가 맡는다.
    - **예외:** `tb_shedlock`은 라이브러리가 컬럼을 정해 둔 테이블이라 공통 컬럼을 넣지 않는다.
- 동시 변경 가능성이 있는 `tb_order`·`tb_payment`에는 `version bigint NOT NULL DEFAULT 0`(JPA `@Version` 낙관적 락용)을 둔다.
- FK는 모두 `ON DELETE` 기본값(NO ACTION). 연쇄 삭제는 쓰지 않는다. 삭제는 `use_yn`·상태값으로 처리한다. `tb_store`·`tb_menu`는 주문 이력이 참조하므로 행을 지우지 않고 `use_yn`을 `N`으로 바꿔 숨긴다.
- 여부 컬럼은 모두 `_yn`(`char(1)`, `Y`/`N`, CHECK). Java는 `boolean` + Hibernate `YesNoConverter`로 매핑한다.
- PostgreSQL은 FK 컬럼에 인덱스를 자동으로 만들지 않는다. 조회에 쓰는 FK 컬럼에 `idx_테이블_컬럼` 인덱스를 만든다(`idx_tb_order_user_id`). UK가 이미 있는 컬럼(`tb_payment.order_id`)은 UK 인덱스로 대신한다.
- `tb_store.category_code`, `tb_order.cancel_reason_code`는 `tb_code`를 FK로 참조하지 않는다. `tb_code`의 PK가 (`group_code`, `code`) 두 컬럼이라 그룹을 함께 저장해야 하는데, 취소 사유는 `CANCEL_REASON`·`REJECT_REASON` 두 그룹을 오간다. `tb_order.canceled_by`(`CUSTOMER`|`OWNER`|`SYSTEM`)가 어느 그룹인지를 정한다 — `CUSTOMER`(손님 취소)는 `CANCEL_REASON`, `OWNER`(가게 거절)는 `REJECT_REASON`, `SYSTEM`(결제 대기 만료 등)은 사유 코드 없이 취소된다. 값 검증은 서비스에서 한다.
- 개인정보 컬럼(`~_enc`)은 `text`, 검색용 해시(`~_hash`)는 `varchar(64)`. 코멘트에 "AES-256-GCM 암호화" / "검색용 HMAC-SHA256"을 적는다 (db.md).

## ERD

```mermaid
erDiagram
    tb_user ||--o{ tb_social_account : "간편 로그인"
    tb_user ||--o{ tb_refresh_token : "로그인 유지"
    tb_user ||--o{ tb_store : "사장님(owner_user_id)"
    tb_user ||--o{ tb_order : "손님"
    tb_store ||--o{ tb_menu : ""
    tb_store ||--o{ tb_order : ""
    tb_order ||--|{ tb_order_item : ""
    tb_menu ||--o{ tb_order_item : "주문 시점 복사"
    tb_order ||--o| tb_payment : "주문당 1건"
    tb_attach_file_group ||--|{ tb_attach_file : ""
    tb_attach_file_group |o--o{ tb_store : "대표 사진"
    tb_attach_file_group |o--o{ tb_menu : "메뉴 사진"
    tb_code_group ||--|{ tb_code : ""
```

## 이후 작업에서 챙길 것

- **Entity 작업**: `use_yn` 등 `_yn`(`char(1)`)은 `boolean` + `YesNoConverter`로 매핑하고 `ddl-auto: validate` 기동을 확인한다.
- **예약 작업(ShedLock)**: `tb_shedlock`은 `timestamp`(README 스키마)라 LockProvider에 `usingDbTime()`을 쓰고, 테이블 이름 `tb_shedlock`을 지정한다.
- **인덱스**: 결제 대기 만료·사장님 주문 목록 작업 때 `tb_order (store_id, order_status)`·`(order_status, created_at)` 인덱스를 새 마이그레이션으로 검토한다.
- **테스트**: `SchemaMigrationTest`는 테이블 목록·코드 건수를 정확히 비교한다. 마이그레이션으로 테이블·코드를 추가하면 이 테스트도 함께 고친다.
