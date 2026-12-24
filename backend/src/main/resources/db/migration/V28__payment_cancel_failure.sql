-- V28 환불 실패 기록: 실패 이유, 마지막 시도, 실패 횟수 (ADR 0041)
ALTER TABLE tb_payment ADD COLUMN cancel_failure_code varchar(100);
ALTER TABLE tb_payment ADD COLUMN cancel_attempted_at timestamptz;
ALTER TABLE tb_payment ADD COLUMN cancel_failure_count integer NOT NULL DEFAULT 0;

COMMENT ON COLUMN tb_payment.cancel_failure_code IS '마지막 취소 실패 코드 — 토스 에러 코드, 응답이 없으면 NO_RESPONSE. 실패한 적이 없으면 NULL';
COMMENT ON COLUMN tb_payment.cancel_attempted_at IS '마지막으로 취소에 실패한 일시 — 실패한 적이 없으면 NULL';
COMMENT ON COLUMN tb_payment.cancel_failure_count IS '취소에 실패한 횟수 — 많을수록 다음 시도까지 오래 기다린다';
