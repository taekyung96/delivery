# DB 스키마

- 기준 마이그레이션: `backend/src/main/resources/db/migration/V1__init_schema.sql`
- 컬럼 상세는 DB 코멘트(`COMMENT ON`)가 원본이다. 이 문서는 전체 구조를 보는 용도다.
- 스키마를 바꾸는 마이그레이션을 추가하면 이 문서의 표·ERD도 같이 고친다.

## 테이블 13개

| 테이블              | 역할                                 | 주요 제약                                                                                                      |
| ------------------- | ------------------------------------ | -------------------------------------------------------------------------------------------------------------- |
| `attach_file_group` | 첨부파일 묶음                        | —                                                                                                              |
| `attach_file`       | 첨부파일 1건                         | FK → `attach_file_group`, UK `stored_name`, `use_yn` CHECK                                                     |
| `member`            | 회원 (역할 3종)                      | UK `email_hash` (NULL 여러 건 허용)                                                                            |
| `social_account`    | 간편 로그인 연결                     | FK → `member`, UK (`provider`, `provider_user_id`)                                                             |
| `refresh_token`     | Refresh 토큰 해시                    | FK → `member`, UK `token_hash`                                                                                 |
| `code_group`        | 표시용 코드 그룹                     | `use_yn` CHECK                                                                                                 |
| `code`              | 표시용 코드 값                       | PK (`group_code`, `code`), FK → `code_group`                                                                   |
| `store`             | 가게                                 | FK → `member`(사장님), FK → `attach_file_group`, 금액 ≥ 0, `use_yn` CHECK                                      |
| `menu`              | 메뉴                                 | FK → `store`, FK → `attach_file_group`, 가격 ≥ 0, `use_yn` CHECK                                               |
| `customer_order`    | 주문                                 | UK `order_no`, FK → `member`·`store`, 총액 = 메뉴 금액 + 배달팁. 취소 주체 `canceled_by`로 사유 코드 그룹 결정 |
| `order_item`        | 주문 메뉴 (주문 시점 이름·가격)      | FK → `customer_order`·`menu`, 수량 ≥ 1                                                                         |
| `payment`           | 결제 승인 결과                       | UK `order_id`(주문당 결제 1건), UK `payment_key`, FK → `customer_order`                                        |
| `shedlock`          | 예약 작업 잠금 (ShedLock 라이브러리) | PK `name`                                                                                                      |

## 공통 규칙

- PK는 `bigserial`(자동 증가 정수). JPA는 `GenerationType.IDENTITY`로 매핑한다.
- 모든 테이블에 `created_at`·`updated_at`(`timestamptz NOT NULL DEFAULT now()`). `updated_at` 갱신은 DB 트리거가 아니라 JPA(Entity 작업 때)가 맡는다.
    - **예외:** `shedlock`은 라이브러리가 컬럼을 정해 둔 테이블이라 공통 컬럼을 넣지 않는다.
- 동시 변경 가능성이 있는 `customer_order`·`payment`에는 `version bigint NOT NULL DEFAULT 0`(JPA `@Version` 낙관적 락용)을 둔다.
- FK는 모두 `ON DELETE` 기본값(NO ACTION). 연쇄 삭제는 쓰지 않는다. 삭제는 `use_yn`·상태값으로 처리한다. `store`·`menu`는 주문 이력이 참조하므로 행을 지우지 않고 `use_yn`(`store_use_yn_ck`·`menu_use_yn_ck`)을 `N`으로 바꿔 숨긴다.
- PostgreSQL은 FK 컬럼에 인덱스를 자동으로 만들지 않는다. 조회에 쓰는 FK 컬럼에 `idx_테이블_컬럼` 인덱스를 만든다. UK가 이미 있는 컬럼(`payment.order_id`)은 UK 인덱스로 대신한다.
- `store.category_code`, `customer_order.cancel_reason_code`는 `code` 테이블을 FK로 참조하지 않는다. `code`의 PK가 (`group_code`, `code`) 두 컬럼이라 그룹을 함께 저장해야 하는데, 취소 사유는 `CANCEL_REASON`·`REJECT_REASON` 두 그룹을 오간다. `customer_order.canceled_by`(`CUSTOMER`|`OWNER`|`SYSTEM`)가 어느 그룹인지를 정한다 — `CUSTOMER`(손님 취소)는 `CANCEL_REASON`, `OWNER`(가게 거절)는 `REJECT_REASON`, `SYSTEM`(결제 대기 만료 등)은 사유 코드 없이 취소된다. 값 검증은 서비스에서 한다.
- 개인정보 컬럼(`~_enc`)은 `text`, 검색용 해시(`~_hash`)는 `varchar(64)`. 코멘트에 "AES-256-GCM 암호화" / "검색용 HMAC-SHA256"을 적는다 (db.md).

## ERD

```mermaid
erDiagram
    member ||--o{ social_account : "간편 로그인"
    member ||--o{ refresh_token : "로그인 유지"
    member ||--o{ store : "사장님"
    member ||--o{ customer_order : "손님"
    store ||--o{ menu : ""
    store ||--o{ customer_order : ""
    customer_order ||--|{ order_item : ""
    menu ||--o{ order_item : "주문 시점 복사"
    customer_order ||--o| payment : "주문당 1건"
    attach_file_group ||--|{ attach_file : ""
    attach_file_group |o--o{ store : "대표 사진"
    attach_file_group |o--o{ menu : "메뉴 사진"
    code_group ||--|{ code : ""
```

## 이후 작업에서 챙길 것

스키마 변경은 필요 없고, 다음 작업에서 아래를 감안해 구현한다.

- **Entity 작업**: `use_yn`(`char(1)`)은 `String` 기본 매핑(`varchar`)과 달라 `ddl-auto: validate`에서 실패할 수 있다 → `@JdbcTypeCode(SqlTypes.CHAR)` 또는 Y/N 컨버터로 매핑하고 기동 확인. `updated_at`은 DB가 자동 갱신하지 않으므로 JPA Auditing(`@LastModifiedDate`) 등으로 채운다.
- **예약 작업(ShedLock)**: `shedlock`은 `timestamp`(README 스키마)라 LockProvider에 `usingDbTime()`을 반드시 쓴다.
- **로그인 작업**: Refresh 토큰 동시 재발급은 `UPDATE ... SET is_revoked = true WHERE id = ? AND is_revoked = false`의 변경 행 수로 판정한다.
- **인덱스**: 결제 대기 만료·사장님 주문 목록 작업 때 `customer_order (store_id, status)`·`(status, created_at)` 인덱스를 V2로 검토한다.
- **테스트**: `SchemaMigrationTest`는 테이블 목록·코드 건수를 정확히 비교한다. 마이그레이션으로 테이블·코드를 추가하면 이 테스트도 함께 고친다.
