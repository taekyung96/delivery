-- 메뉴 옵션과 주문 옵션 (ADR 0030)

CREATE TABLE tb_menu_option_group (
    menu_option_group_id bigserial   NOT NULL,
    menu_id              bigint      NOT NULL,
    option_group_name    varchar(30) NOT NULL,
    required_yn          char(1)     NOT NULL DEFAULT 'N',
    max_select_count     integer     NOT NULL DEFAULT 1,
    sort_order           integer     NOT NULL DEFAULT 0,
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_menu_option_group_pk PRIMARY KEY (menu_option_group_id),
    CONSTRAINT tb_menu_option_group_menu_id_fk FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id),
    CONSTRAINT tb_menu_option_group_required_yn_ck CHECK (required_yn IN ('Y', 'N')),
    CONSTRAINT tb_menu_option_group_max_select_count_ck CHECK (max_select_count >= 1)
);
CREATE INDEX idx_tb_menu_option_group_menu_id ON tb_menu_option_group (menu_id);

COMMENT ON TABLE tb_menu_option_group IS '메뉴 옵션 그룹(맛, 추가 토핑 등) — 메뉴마다 따로 가진다 (메뉴당 최대 10개)';
COMMENT ON COLUMN tb_menu_option_group.menu_option_group_id IS '메뉴 옵션 그룹 ID';
COMMENT ON COLUMN tb_menu_option_group.menu_id IS '메뉴 ID';
COMMENT ON COLUMN tb_menu_option_group.option_group_name IS '옵션 그룹 이름 (1~30자, 같은 메뉴 안에서 중복 불가 — 서비스에서 확인)';
COMMENT ON COLUMN tb_menu_option_group.required_yn IS '필수 선택 여부 — Y(1개 이상 골라야 함) | N(안 골라도 됨)';
COMMENT ON COLUMN tb_menu_option_group.max_select_count IS '최대 선택 수 (1 이상, 선택지 수 이하)';
COMMENT ON COLUMN tb_menu_option_group.sort_order IS '메뉴 안 그룹 표시 순서 (작을수록 위, 같으면 ID 순)';
COMMENT ON COLUMN tb_menu_option_group.created_at IS '생성 일시';
COMMENT ON COLUMN tb_menu_option_group.updated_at IS '수정 일시';

CREATE TABLE tb_menu_option (
    menu_option_id       bigserial   NOT NULL,
    menu_option_group_id bigint      NOT NULL,
    option_name          varchar(30) NOT NULL,
    extra_amount         bigint      NOT NULL DEFAULT 0,
    sold_out_yn          char(1)     NOT NULL DEFAULT 'N',
    sort_order           integer     NOT NULL DEFAULT 0,
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_menu_option_pk PRIMARY KEY (menu_option_id),
    CONSTRAINT tb_menu_option_menu_option_group_id_fk FOREIGN KEY (menu_option_group_id)
        REFERENCES tb_menu_option_group (menu_option_group_id),
    CONSTRAINT tb_menu_option_extra_amount_ck CHECK (extra_amount >= 0),
    CONSTRAINT tb_menu_option_sold_out_yn_ck CHECK (sold_out_yn IN ('Y', 'N'))
);
CREATE INDEX idx_tb_menu_option_menu_option_group_id ON tb_menu_option (menu_option_group_id);

COMMENT ON TABLE tb_menu_option IS '메뉴 옵션 선택지(순한맛, 치즈 가루 등) (그룹당 1~30개)';
COMMENT ON COLUMN tb_menu_option.menu_option_id IS '메뉴 옵션 선택지 ID';
COMMENT ON COLUMN tb_menu_option.menu_option_group_id IS '메뉴 옵션 그룹 ID';
COMMENT ON COLUMN tb_menu_option.option_name IS '선택지 이름 (1~30자, 같은 그룹 안에서 중복 불가 — 서비스에서 확인)';
COMMENT ON COLUMN tb_menu_option.extra_amount IS '추가 금액 (원, 0이면 추가 금액 없음)';
COMMENT ON COLUMN tb_menu_option.sold_out_yn IS '품절 여부 — Y(품절) | N(판매 중)';
COMMENT ON COLUMN tb_menu_option.sort_order IS '그룹 안 선택지 표시 순서 (작을수록 위, 같으면 ID 순)';
COMMENT ON COLUMN tb_menu_option.created_at IS '생성 일시';
COMMENT ON COLUMN tb_menu_option.updated_at IS '수정 일시';

CREATE TABLE tb_order_item_option (
    order_item_option_id bigserial   NOT NULL,
    order_item_id        bigint      NOT NULL,
    option_group_name    varchar(30) NOT NULL,
    option_name          varchar(30) NOT NULL,
    extra_amount         bigint      NOT NULL DEFAULT 0,
    sort_order           integer     NOT NULL DEFAULT 0,
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_order_item_option_pk PRIMARY KEY (order_item_option_id),
    CONSTRAINT tb_order_item_option_order_item_id_fk FOREIGN KEY (order_item_id)
        REFERENCES tb_order_item (order_item_id),
    CONSTRAINT tb_order_item_option_extra_amount_ck CHECK (extra_amount >= 0)
);
CREATE INDEX idx_tb_order_item_option_order_item_id ON tb_order_item_option (order_item_id);

COMMENT ON TABLE tb_order_item_option IS '주문 메뉴의 옵션 — 주문 시점의 이름·금액 복사본 (메뉴 옵션 테이블을 참조하지 않는다)';
COMMENT ON COLUMN tb_order_item_option.order_item_option_id IS '주문 옵션 ID';
COMMENT ON COLUMN tb_order_item_option.order_item_id IS '주문 메뉴 ID';
COMMENT ON COLUMN tb_order_item_option.option_group_name IS '주문 시점의 옵션 그룹 이름';
COMMENT ON COLUMN tb_order_item_option.option_name IS '주문 시점의 선택지 이름';
COMMENT ON COLUMN tb_order_item_option.extra_amount IS '주문 시점의 추가 금액 (원, 메뉴 1개 기준)';
COMMENT ON COLUMN tb_order_item_option.sort_order IS '주문 메뉴 안 표시 순서 (작을수록 위)';
COMMENT ON COLUMN tb_order_item_option.created_at IS '생성 일시';
COMMENT ON COLUMN tb_order_item_option.updated_at IS '수정 일시';

COMMENT ON COLUMN tb_order_item.unit_price IS '주문 시점의 메뉴 1개 가격 (원) — 옵션 추가 금액을 더한 값';
