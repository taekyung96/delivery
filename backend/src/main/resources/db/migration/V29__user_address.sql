-- V29 손님이 저장한 배송지 (ADR 0042)
CREATE TABLE tb_user_address (
    user_address_id    bigserial   NOT NULL,
    user_id            bigint      NOT NULL,
    address_name       varchar(20) NOT NULL,
    address_enc        text        NOT NULL,
    address_detail_enc text,
    receiver_phone_enc text        NOT NULL,
    default_yn         char(1)     NOT NULL DEFAULT 'N',
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_user_address_pk PRIMARY KEY (user_address_id),
    CONSTRAINT tb_user_address_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_user_address_default_yn_ck CHECK (default_yn IN ('Y', 'N'))
);

CREATE INDEX idx_tb_user_address_user_id ON tb_user_address (user_id);
CREATE UNIQUE INDEX tb_user_address_default_uk ON tb_user_address (user_id) WHERE default_yn = 'Y';

COMMENT ON TABLE tb_user_address IS '손님 배송지 — 주문할 때 고르면 값이 tb_order로 복사된다. 회원당 10곳까지';
COMMENT ON COLUMN tb_user_address.user_address_id IS '배송지 ID';
COMMENT ON COLUMN tb_user_address.user_id IS '손님 회원 ID';
COMMENT ON COLUMN tb_user_address.address_name IS '배송지 이름 — 집, 회사 등 손님이 정한 이름';
COMMENT ON COLUMN tb_user_address.address_enc IS '주소 — AES-256-GCM 암호화';
COMMENT ON COLUMN tb_user_address.address_detail_enc IS '상세 주소 — AES-256-GCM 암호화. 없으면 NULL';
COMMENT ON COLUMN tb_user_address.receiver_phone_enc IS '받는 사람 연락처 — AES-256-GCM 암호화';
COMMENT ON COLUMN tb_user_address.default_yn IS '기본 배송지 여부 — Y(주문서에 먼저 채움) | N. 회원당 Y는 1개';
COMMENT ON COLUMN tb_user_address.created_at IS '등록 일시';
COMMENT ON COLUMN tb_user_address.updated_at IS '수정 일시';
