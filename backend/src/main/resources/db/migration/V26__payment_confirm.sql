-- V26 토스 결제 승인: 결제 수단, 실패 코드, 취소 일시, 재확인·만료 조회용 인덱스 (ADR 0039)
ALTER TABLE tb_payment ADD COLUMN payment_method varchar(30);
ALTER TABLE tb_payment ADD COLUMN failure_code varchar(100);
ALTER TABLE tb_payment ADD COLUMN canceled_at timestamptz;
CREATE INDEX idx_tb_payment_unsettled ON tb_payment (created_at) WHERE payment_status IN ('CONFIRMING', 'CANCEL_PENDING');
CREATE INDEX idx_tb_order_payment_pending ON tb_order (created_at) WHERE order_status = 'PAYMENT_PENDING';

COMMENT ON TABLE tb_payment IS '결제 — 토스페이먼츠 승인 결과. 주문 1건에 1건';
COMMENT ON COLUMN tb_payment.payment_method IS '결제 수단 — 토스가 준 이름 (카드, 간편결제 등). 승인 전이면 NULL';
COMMENT ON COLUMN tb_payment.failure_code IS '승인 실패 코드 — 토스 에러 코드. 실패가 아니면 NULL';
COMMENT ON COLUMN tb_payment.canceled_at IS '결제 취소가 끝난 일시 — 취소 전이면 NULL';
COMMENT ON COLUMN tb_payment.payment_status IS '결제 상태 — CONFIRMING(승인 결과 확인 중) | DONE(승인 완료) | FAILED(승인 실패) | CANCEL_PENDING(취소해야 함, 재시도 대상) | CANCELED(전액 취소). Java enum PaymentStatus가 단일 출처';
