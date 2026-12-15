---
paths:
    - "backend/src/main/resources/db/**"
    - "backend/src/main/resources/mapper/**"
    - "backend/**/entity/**"
---

# DB 규칙 (PostgreSQL · Flyway)

## 이름

- 테이블·컬럼은 소문자 snake_case, 테이블명은 단수형
- 제약조건은 `테이블_컬럼_제약` 형태 — PK `~_pk`, FK `~_fk`, UK `~_uk`, Check `~_ck`, Index `idx_~`
  예: `payment_payment_key_uk`, `order_item_order_id_fk`, `idx_menu_store_id`
- 주문 테이블은 `customer_order`로 한다. `order`는 SQL 예약어라 쓰지 않는다. (`order_item`처럼 예약어가 아닌 이름은 그대로 쓴다)

- 앱에서 암호화한 컬럼은 `~_enc`(타입 `text`), 검색용 해시 컬럼은 `~_hash`(타입 `varchar(64)`, unique 또는 index)로 짓는다. (ADR 0010)
- 암호화 컬럼의 `COMMENT ON`에는 "AES-256-GCM 암호화"를, 해시 컬럼에는 "검색용 HMAC-SHA256"을 적는다.

## 스키마 변경 — Flyway

- 모든 스키마 변경은 Flyway 마이그레이션 파일로 한다. 위치: `backend/src/main/resources/db/migration/V<n>__설명.sql`
- **적용된 마이그레이션 파일은 수정하지 않는다.** 체크섬(파일 내용으로 만든 검증값)이 달라져 서버 기동이 실패한다. 고칠 내용은 새 버전 파일로 추가한다.
- JPA의 `ddl-auto`는 `validate`로 둔다. JPA가 테이블을 자동 생성·변경하지 않게 한다.

## [필수] 코멘트

- **모든 테이블과 모든 컬럼에 `COMMENT ON`을 단다.**
- 새 테이블은 `CREATE TABLE`과 **같은 마이그레이션 파일 안에** `COMMENT ON TABLE`·`COMMENT ON COLUMN`을 함께 적는다. 나중에 따로 추가하지 않는다.
- 코멘트는 한국어로, 컬럼은 "무엇인지 + 값의 의미"까지 쓴다.

```sql
CREATE TABLE payment (
    id          bigserial    NOT NULL,
    order_id    bigint       NOT NULL,
    payment_key varchar(200) NOT NULL,
    amount      bigint       NOT NULL,
    status      varchar(30)  NOT NULL,
    CONSTRAINT payment_pk PRIMARY KEY (id),
    CONSTRAINT payment_payment_key_uk UNIQUE (payment_key)
);

COMMENT ON TABLE payment IS '결제 — 토스페이먼츠 승인 결과';
COMMENT ON COLUMN payment.id IS '결제 ID';
COMMENT ON COLUMN payment.order_id IS '주문 ID';
COMMENT ON COLUMN payment.payment_key IS '토스 결제 키 — 승인·취소·조회 요청에 사용';
COMMENT ON COLUMN payment.amount IS '결제 금액 (원)';
COMMENT ON COLUMN payment.status IS '결제 상태 — DONE(승인 완료) | CANCELED(전액 취소) | PARTIAL_CANCELED(부분 취소)';
```

- 코멘트 누락 점검 쿼리:

```sql
-- 코멘트 없는 테이블
SELECT c.relname AS table_name
FROM pg_class c
JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'public' AND c.relkind = 'r'
  AND c.relname <> 'flyway_schema_history'
  AND obj_description(c.oid, 'pg_class') IS NULL;

-- 코멘트 없는 컬럼
SELECT c.relname AS table_name, a.attname AS column_name
FROM pg_class c
JOIN pg_namespace n ON n.oid = c.relnamespace
JOIN pg_attribute a ON a.attrelid = c.oid
WHERE n.nspname = 'public' AND c.relkind = 'r'
  AND c.relname <> 'flyway_schema_history'
  AND a.attnum > 0 AND NOT a.attisdropped
  AND col_description(c.oid, a.attnum) IS NULL;
```

## 데이터

- 모든 테이블에 `created_at`, `updated_at`을 둔다.
- 주문 시점의 메뉴명·가격·배송지는 주문 쪽 테이블에 복사해 둔다. 원본이 바뀌어도 과거 주문은 그대로여야 한다.
- 금액 컬럼은 정수(`bigint`, 원 단위)로 저장한다. 소수(`double`)를 쓰지 않는다.
- 사용 여부는 `use_yn`(`char(1)`, `'Y'` / `'N'`만 허용)으로 한다. 그 외 상태 여부 컬럼은 `is_~`(`boolean`)으로 한다 (예: `is_open`, `is_sold_out`).
    ```sql
    use_yn char(1) NOT NULL DEFAULT 'Y',
    CONSTRAINT code_use_yn_ck CHECK (use_yn IN ('Y', 'N'))
    ```
