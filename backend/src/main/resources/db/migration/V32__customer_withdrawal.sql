-- V32 손님 탈퇴 (ADR 0047)
ALTER TABLE tb_user DROP CONSTRAINT tb_user_user_status_ck;
ALTER TABLE tb_user
    ADD COLUMN withdrawn_at timestamptz,
    ADD CONSTRAINT tb_user_user_status_ck CHECK (user_status IN ('ACTIVE', 'SUSPENDED', 'WITHDRAWN')),
    ADD CONSTRAINT tb_user_withdrawn_at_ck CHECK ((user_status = 'WITHDRAWN') = (withdrawn_at IS NOT NULL));

COMMENT ON COLUMN tb_user.user_status IS '계정 상태 — ACTIVE(정상) | SUSPENDED(정지) | WITHDRAWN(탈퇴, 손님만)';
COMMENT ON COLUMN tb_user.withdrawn_at IS '탈퇴 일시 — 탈퇴하지 않았으면 NULL';

ALTER TABLE tb_order
    ALTER COLUMN receiver_phone_enc DROP NOT NULL,
    ALTER COLUMN delivery_address_enc DROP NOT NULL;

COMMENT ON COLUMN tb_order.receiver_phone_enc IS '받는 사람 연락처 — AES-256-GCM 암호화. 손님이 탈퇴하면 NULL';
COMMENT ON COLUMN tb_order.delivery_address_enc IS '배송지 주소 — AES-256-GCM 암호화. 손님이 탈퇴하면 NULL';
