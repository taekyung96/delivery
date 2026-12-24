-- V27 손님 주문 취소: 직접 적은 취소 사유
ALTER TABLE tb_order ADD COLUMN cancel_reason_memo varchar(100);

COMMENT ON COLUMN tb_order.cancel_reason_memo IS '손님이 직접 적은 취소 사유 (100자) — 취소 사유가 기타(ETC)일 때만. 그 밖에는 NULL';
