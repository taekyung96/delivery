-- V2: DB 명명 규칙 정리 — tb_ 접두어 + 풀네임 컬럼 (.notes/2026-12-16-naming-standard.md)
-- 테이블·컬럼·제약조건·인덱스·시퀀스 이름을 전부 바꾸고, boolean 컬럼 3개를 _yn char(1)로 바꾼다.
-- V1은 적용·커밋된 파일이라 수정하지 않는다 (체크섬 보존).

-- =========================================================
-- 첨부파일 (ADR 0008)
-- =========================================================
ALTER TABLE attach_file_group RENAME TO tb_attach_file_group;
ALTER TABLE tb_attach_file_group RENAME COLUMN id TO attach_file_group_id;
ALTER TABLE tb_attach_file_group RENAME CONSTRAINT attach_file_group_pk TO tb_attach_file_group_pk;
ALTER SEQUENCE attach_file_group_id_seq RENAME TO tb_attach_file_group_attach_file_group_id_seq;

ALTER TABLE attach_file RENAME TO tb_attach_file;
ALTER TABLE tb_attach_file RENAME COLUMN id TO attach_file_id;
ALTER TABLE tb_attach_file RENAME COLUMN file_group_id TO attach_file_group_id;
ALTER TABLE tb_attach_file RENAME CONSTRAINT attach_file_pk TO tb_attach_file_pk;
ALTER TABLE tb_attach_file RENAME CONSTRAINT attach_file_stored_name_uk TO tb_attach_file_stored_name_uk;
ALTER TABLE tb_attach_file RENAME CONSTRAINT attach_file_file_group_id_fk TO tb_attach_file_attach_file_group_id_fk;
ALTER TABLE tb_attach_file RENAME CONSTRAINT attach_file_file_size_ck TO tb_attach_file_file_size_ck;
ALTER TABLE tb_attach_file RENAME CONSTRAINT attach_file_use_yn_ck TO tb_attach_file_use_yn_ck;
ALTER INDEX idx_attach_file_file_group_id RENAME TO idx_tb_attach_file_attach_file_group_id;
ALTER SEQUENCE attach_file_id_seq RENAME TO tb_attach_file_attach_file_id_seq;

COMMENT ON TABLE tb_attach_file_group IS '첨부파일 그룹 — 여러 파일을 하나로 묶는 단위. 사용하는 쪽(tb_store, tb_menu)은 이 ID만 가진다';

-- =========================================================
-- 회원·로그인 (ADR 0006, 0010) — member → user
-- =========================================================
ALTER TABLE member RENAME TO tb_user;
ALTER TABLE tb_user RENAME COLUMN id TO user_id;
ALTER TABLE tb_user RENAME COLUMN email_enc TO user_email_enc;
ALTER TABLE tb_user RENAME COLUMN email_hash TO user_email_hash;
ALTER TABLE tb_user RENAME COLUMN password TO user_password;
ALTER TABLE tb_user RENAME COLUMN nickname TO user_name;
ALTER TABLE tb_user RENAME COLUMN role TO user_role;
ALTER TABLE tb_user RENAME CONSTRAINT member_pk TO tb_user_pk;
ALTER TABLE tb_user RENAME CONSTRAINT member_email_hash_uk TO tb_user_user_email_hash_uk;
ALTER SEQUENCE member_id_seq RENAME TO tb_user_user_id_seq;

COMMENT ON COLUMN tb_user.user_name IS '이름 — 화면 표시용';
COMMENT ON COLUMN tb_user.user_role IS '역할 — CUSTOMER(손님) | OWNER(사장님) | ADMIN(운영자). Java enum UserRole이 단일 출처';

ALTER TABLE social_account RENAME TO tb_social_account;
ALTER TABLE tb_social_account RENAME COLUMN id TO social_account_id;
ALTER TABLE tb_social_account RENAME COLUMN member_id TO user_id;
ALTER TABLE tb_social_account RENAME CONSTRAINT social_account_pk TO tb_social_account_pk;
ALTER TABLE tb_social_account RENAME CONSTRAINT social_account_provider_provider_user_id_uk TO tb_social_account_provider_provider_user_id_uk;
ALTER TABLE tb_social_account RENAME CONSTRAINT social_account_member_id_fk TO tb_social_account_user_id_fk;
ALTER INDEX idx_social_account_member_id RENAME TO idx_tb_social_account_user_id;
ALTER SEQUENCE social_account_id_seq RENAME TO tb_social_account_social_account_id_seq;

ALTER TABLE refresh_token RENAME TO tb_refresh_token;
ALTER TABLE tb_refresh_token RENAME COLUMN id TO refresh_token_id;
ALTER TABLE tb_refresh_token RENAME COLUMN member_id TO user_id;
-- is_revoked(boolean) → revoked_yn(char(1)): 기본값을 지우고 타입을 바꾼 뒤 Y/N 기본값·CHECK를 다시 건다
ALTER TABLE tb_refresh_token RENAME COLUMN is_revoked TO revoked_yn;
ALTER TABLE tb_refresh_token ALTER COLUMN revoked_yn DROP DEFAULT;
ALTER TABLE tb_refresh_token ALTER COLUMN revoked_yn TYPE char(1) USING CASE WHEN revoked_yn THEN 'Y' ELSE 'N' END;
ALTER TABLE tb_refresh_token ALTER COLUMN revoked_yn SET DEFAULT 'N';
ALTER TABLE tb_refresh_token ADD CONSTRAINT tb_refresh_token_revoked_yn_ck CHECK (revoked_yn IN ('Y', 'N'));
ALTER TABLE tb_refresh_token RENAME CONSTRAINT refresh_token_pk TO tb_refresh_token_pk;
ALTER TABLE tb_refresh_token RENAME CONSTRAINT refresh_token_token_hash_uk TO tb_refresh_token_token_hash_uk;
ALTER TABLE tb_refresh_token RENAME CONSTRAINT refresh_token_member_id_fk TO tb_refresh_token_user_id_fk;
ALTER INDEX idx_refresh_token_member_id RENAME TO idx_tb_refresh_token_user_id;
ALTER SEQUENCE refresh_token_id_seq RENAME TO tb_refresh_token_refresh_token_id_seq;

COMMENT ON COLUMN tb_refresh_token.revoked_yn IS '폐기 여부 — Y(폐기)면 사용 불가 (로그아웃, 교체됨, 재사용 감지)';

-- =========================================================
-- 표시용 코드값 (ADR 0005) — 컬럼은 그대로, 테이블만 tb_ 접두어
-- =========================================================
ALTER TABLE code_group RENAME TO tb_code_group;
ALTER TABLE tb_code_group RENAME CONSTRAINT code_group_pk TO tb_code_group_pk;
ALTER TABLE tb_code_group RENAME CONSTRAINT code_group_use_yn_ck TO tb_code_group_use_yn_ck;

ALTER TABLE code RENAME TO tb_code;
ALTER TABLE tb_code RENAME CONSTRAINT code_pk TO tb_code_pk;
ALTER TABLE tb_code RENAME CONSTRAINT code_group_code_fk TO tb_code_group_code_fk;
ALTER TABLE tb_code RENAME CONSTRAINT code_use_yn_ck TO tb_code_use_yn_ck;

-- =========================================================
-- 가게·메뉴
-- =========================================================
ALTER TABLE store RENAME TO tb_store;
ALTER TABLE tb_store RENAME COLUMN id TO store_id;
ALTER TABLE tb_store RENAME COLUMN owner_id TO owner_user_id;
ALTER TABLE tb_store RENAME COLUMN name TO store_name;
-- is_open(boolean) → open_yn(char(1))
ALTER TABLE tb_store RENAME COLUMN is_open TO open_yn;
ALTER TABLE tb_store ALTER COLUMN open_yn DROP DEFAULT;
ALTER TABLE tb_store ALTER COLUMN open_yn TYPE char(1) USING CASE WHEN open_yn THEN 'Y' ELSE 'N' END;
ALTER TABLE tb_store ALTER COLUMN open_yn SET DEFAULT 'N';
ALTER TABLE tb_store ADD CONSTRAINT tb_store_open_yn_ck CHECK (open_yn IN ('Y', 'N'));
ALTER TABLE tb_store RENAME COLUMN image_file_group_id TO image_attach_file_group_id;
ALTER TABLE tb_store RENAME CONSTRAINT store_pk TO tb_store_pk;
ALTER TABLE tb_store RENAME CONSTRAINT store_owner_id_fk TO tb_store_owner_user_id_fk;
ALTER TABLE tb_store RENAME CONSTRAINT store_image_file_group_id_fk TO tb_store_image_attach_file_group_id_fk;
ALTER TABLE tb_store RENAME CONSTRAINT store_min_order_amount_ck TO tb_store_min_order_amount_ck;
ALTER TABLE tb_store RENAME CONSTRAINT store_delivery_fee_ck TO tb_store_delivery_fee_ck;
ALTER TABLE tb_store RENAME CONSTRAINT store_use_yn_ck TO tb_store_use_yn_ck;
ALTER INDEX idx_store_owner_id RENAME TO idx_tb_store_owner_user_id;
ALTER SEQUENCE store_id_seq RENAME TO tb_store_store_id_seq;

COMMENT ON COLUMN tb_store.delivery_fee IS '배달팁 (원) — 주문할 때 tb_order.delivery_fee로 복사';
COMMENT ON COLUMN tb_store.open_yn IS '영업 중 여부 — Y(영업 중)일 때만 주문 가능';

ALTER TABLE menu RENAME TO tb_menu;
ALTER TABLE tb_menu RENAME COLUMN id TO menu_id;
ALTER TABLE tb_menu RENAME COLUMN name TO menu_name;
ALTER TABLE tb_menu RENAME COLUMN price TO menu_price;
-- is_sold_out(boolean) → sold_out_yn(char(1))
ALTER TABLE tb_menu RENAME COLUMN is_sold_out TO sold_out_yn;
ALTER TABLE tb_menu ALTER COLUMN sold_out_yn DROP DEFAULT;
ALTER TABLE tb_menu ALTER COLUMN sold_out_yn TYPE char(1) USING CASE WHEN sold_out_yn THEN 'Y' ELSE 'N' END;
ALTER TABLE tb_menu ALTER COLUMN sold_out_yn SET DEFAULT 'N';
ALTER TABLE tb_menu ADD CONSTRAINT tb_menu_sold_out_yn_ck CHECK (sold_out_yn IN ('Y', 'N'));
ALTER TABLE tb_menu RENAME COLUMN image_file_group_id TO image_attach_file_group_id;
ALTER TABLE tb_menu RENAME CONSTRAINT menu_pk TO tb_menu_pk;
ALTER TABLE tb_menu RENAME CONSTRAINT menu_store_id_fk TO tb_menu_store_id_fk;
ALTER TABLE tb_menu RENAME CONSTRAINT menu_image_file_group_id_fk TO tb_menu_image_attach_file_group_id_fk;
ALTER TABLE tb_menu RENAME CONSTRAINT menu_price_ck TO tb_menu_menu_price_ck;
ALTER TABLE tb_menu RENAME CONSTRAINT menu_use_yn_ck TO tb_menu_use_yn_ck;
ALTER INDEX idx_menu_store_id RENAME TO idx_tb_menu_store_id;
ALTER SEQUENCE menu_id_seq RENAME TO tb_menu_menu_id_seq;

COMMENT ON COLUMN tb_menu.menu_name IS '메뉴 이름 — 주문할 때 tb_order_item.menu_name으로 복사';
COMMENT ON COLUMN tb_menu.menu_price IS '가격 (원) — 주문할 때 tb_order_item.unit_price로 복사';
COMMENT ON COLUMN tb_menu.sold_out_yn IS '품절 여부 — Y(품절)면 주문 불가';
COMMENT ON COLUMN tb_menu.use_yn IS '사용 여부 — Y(사용) | N(삭제 표시, 목록·주문에서 제외). 주문 이력(tb_order_item)이 참조하므로 행은 지우지 않는다';

-- =========================================================
-- 주문·결제 (ADR 0003) — customer_order → tb_order
-- =========================================================
ALTER TABLE customer_order RENAME TO tb_order;
ALTER TABLE tb_order RENAME COLUMN id TO order_id;
ALTER TABLE tb_order RENAME COLUMN member_id TO user_id;
ALTER TABLE tb_order RENAME COLUMN status TO order_status;
ALTER TABLE tb_order RENAME CONSTRAINT customer_order_pk TO tb_order_pk;
ALTER TABLE tb_order RENAME CONSTRAINT customer_order_order_no_uk TO tb_order_order_no_uk;
ALTER TABLE tb_order RENAME CONSTRAINT customer_order_member_id_fk TO tb_order_user_id_fk;
ALTER TABLE tb_order RENAME CONSTRAINT customer_order_store_id_fk TO tb_order_store_id_fk;
ALTER TABLE tb_order RENAME CONSTRAINT customer_order_menu_amount_ck TO tb_order_menu_amount_ck;
ALTER TABLE tb_order RENAME CONSTRAINT customer_order_delivery_fee_ck TO tb_order_delivery_fee_ck;
ALTER TABLE tb_order RENAME CONSTRAINT customer_order_total_amount_ck TO tb_order_total_amount_ck;
ALTER INDEX idx_customer_order_member_id RENAME TO idx_tb_order_user_id;
ALTER INDEX idx_customer_order_store_id RENAME TO idx_tb_order_store_id;
ALTER SEQUENCE customer_order_id_seq RENAME TO tb_order_order_id_seq;

COMMENT ON TABLE tb_order IS '주문 — 주문 시점의 금액·배송지를 복사해 둔다';
COMMENT ON COLUMN tb_order.menu_amount IS '메뉴 금액 합계 (원) — tb_order_item의 unit_price × quantity 합. 최소 주문 금액 검사 기준';
COMMENT ON COLUMN tb_order.delivery_fee IS '배달팁 (원) — 주문 시점의 tb_store.delivery_fee 복사본';

ALTER TABLE order_item RENAME TO tb_order_item;
ALTER TABLE tb_order_item RENAME COLUMN id TO order_item_id;
ALTER TABLE tb_order_item RENAME CONSTRAINT order_item_pk TO tb_order_item_pk;
ALTER TABLE tb_order_item RENAME CONSTRAINT order_item_order_id_fk TO tb_order_item_order_id_fk;
ALTER TABLE tb_order_item RENAME CONSTRAINT order_item_menu_id_fk TO tb_order_item_menu_id_fk;
ALTER TABLE tb_order_item RENAME CONSTRAINT order_item_unit_price_ck TO tb_order_item_unit_price_ck;
ALTER TABLE tb_order_item RENAME CONSTRAINT order_item_quantity_ck TO tb_order_item_quantity_ck;
ALTER INDEX idx_order_item_order_id RENAME TO idx_tb_order_item_order_id;
ALTER SEQUENCE order_item_id_seq RENAME TO tb_order_item_order_item_id_seq;

ALTER TABLE payment RENAME TO tb_payment;
ALTER TABLE tb_payment RENAME COLUMN id TO payment_id;
ALTER TABLE tb_payment RENAME COLUMN amount TO payment_amount;
ALTER TABLE tb_payment RENAME COLUMN status TO payment_status;
ALTER TABLE tb_payment RENAME CONSTRAINT payment_pk TO tb_payment_pk;
ALTER TABLE tb_payment RENAME CONSTRAINT payment_order_id_uk TO tb_payment_order_id_uk;
ALTER TABLE tb_payment RENAME CONSTRAINT payment_payment_key_uk TO tb_payment_payment_key_uk;
ALTER TABLE tb_payment RENAME CONSTRAINT payment_order_id_fk TO tb_payment_order_id_fk;
ALTER TABLE tb_payment RENAME CONSTRAINT payment_amount_ck TO tb_payment_payment_amount_ck;
ALTER SEQUENCE payment_id_seq RENAME TO tb_payment_payment_id_seq;

-- =========================================================
-- 예약 작업 잠금 (ADR 0007, ShedLock) — 컬럼은 라이브러리가 정한 이름이라 그대로
-- =========================================================
ALTER TABLE shedlock RENAME TO tb_shedlock;
ALTER TABLE tb_shedlock RENAME CONSTRAINT shedlock_pk TO tb_shedlock_pk;
