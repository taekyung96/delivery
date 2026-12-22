-- V11 가게 분류를 여러 개(최대 3개) 고를 수 있게 별도 테이블로 분리 (ADR 0024)
CREATE TABLE tb_store_category (
    store_id      bigint      NOT NULL,
    category_code varchar(30) NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_store_category_pk PRIMARY KEY (store_id, category_code),
    CONSTRAINT tb_store_category_store_id_fk FOREIGN KEY (store_id) REFERENCES tb_store (store_id)
);

COMMENT ON TABLE tb_store_category IS '가게 분류 — 가게가 고른 분류 (1~3개)';
COMMENT ON COLUMN tb_store_category.store_id IS '가게 ID';
COMMENT ON COLUMN tb_store_category.category_code IS '가게 분류 — 코드 그룹 STORE_CATEGORY의 코드 값';
COMMENT ON COLUMN tb_store_category.created_at IS '생성 일시';
COMMENT ON COLUMN tb_store_category.updated_at IS '수정 일시';

INSERT INTO tb_store_category (store_id, category_code)
SELECT store_id, category_code FROM tb_store;

ALTER TABLE tb_store DROP COLUMN category_code;
