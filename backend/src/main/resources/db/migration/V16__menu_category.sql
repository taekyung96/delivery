-- 메뉴 카테고리와 메뉴·카테고리 순서 (ADR 0027)

CREATE TABLE tb_menu_category (
    menu_category_id   bigserial   NOT NULL,
    store_id           bigint      NOT NULL,
    menu_category_name varchar(20) NOT NULL,
    sort_order         integer     NOT NULL DEFAULT 0,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_menu_category_pk PRIMARY KEY (menu_category_id),
    CONSTRAINT tb_menu_category_store_id_menu_category_name_uk UNIQUE (store_id, menu_category_name),
    CONSTRAINT tb_menu_category_store_id_fk FOREIGN KEY (store_id) REFERENCES tb_store (store_id)
);

COMMENT ON TABLE tb_menu_category IS '메뉴 카테고리 — 사장님이 가게별로 만든다 (가게당 최대 20개)';
COMMENT ON COLUMN tb_menu_category.menu_category_id IS '메뉴 카테고리 ID';
COMMENT ON COLUMN tb_menu_category.store_id IS '가게 ID';
COMMENT ON COLUMN tb_menu_category.menu_category_name IS '카테고리 이름 (1~20자, 같은 가게 안에서 중복 불가)';
COMMENT ON COLUMN tb_menu_category.sort_order IS '가게 안 카테고리 표시 순서 (작을수록 위, 같으면 ID 순)';
COMMENT ON COLUMN tb_menu_category.created_at IS '생성 일시';
COMMENT ON COLUMN tb_menu_category.updated_at IS '수정 일시';

ALTER TABLE tb_menu ADD COLUMN menu_category_id bigint;
ALTER TABLE tb_menu ADD COLUMN sort_order integer NOT NULL DEFAULT 0;
ALTER TABLE tb_menu ADD CONSTRAINT tb_menu_menu_category_id_fk
    FOREIGN KEY (menu_category_id) REFERENCES tb_menu_category (menu_category_id);
CREATE INDEX idx_tb_menu_menu_category_id ON tb_menu (menu_category_id);

COMMENT ON COLUMN tb_menu.menu_category_id IS '메뉴 카테고리 ID (없으면 분류 없음)';
COMMENT ON COLUMN tb_menu.sort_order IS '카테고리 안 메뉴 표시 순서 (작을수록 위, 같으면 ID 순)';
