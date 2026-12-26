-- V34 멱등 키 응답 암호화와 결제 재확인 순서 (ADR 0049)

-- 이미 쌓인 응답은 암호화되지 않았고 재요청에만 쓰는 값이라 지운다
DELETE FROM tb_idempotency_key;
ALTER TABLE tb_idempotency_key RENAME COLUMN response_body TO response_body_enc;
CREATE INDEX idx_tb_idempotency_key_created_at ON tb_idempotency_key (created_at);

COMMENT ON TABLE tb_idempotency_key IS '멱등 키 — 같은 키로 다시 온 생성 요청에 처음 결과를 그대로 돌려줘 이중 저장을 막는다 (ADR 0021). 24시간 지난 행은 매일 예약 작업이 지운다';
COMMENT ON COLUMN tb_idempotency_key.response_body_enc IS '처음 처리 결과의 응답 본문(JSON) — AES-256-GCM 암호화. 재요청에 그대로 돌려준다. 완료 전이면 NULL';

ALTER TABLE tb_payment ADD COLUMN confirm_checked_at timestamptz;
COMMENT ON COLUMN tb_payment.confirm_checked_at IS '승인 결과를 마지막으로 다시 확인하기 시작한 일시 — 다시 확인한 적이 없으면 NULL';
