-- V10 사장님 주문 접수: 결제·수락·완료 시각, 조리 예상 시간, 테스트 주문 표시 (ADR 0023)
ALTER TABLE tb_order ADD COLUMN paid_at timestamptz;
ALTER TABLE tb_order ADD COLUMN accepted_at timestamptz;
ALTER TABLE tb_order ADD COLUMN completed_at timestamptz;
ALTER TABLE tb_order ADD COLUMN expected_cook_minutes integer;
ALTER TABLE tb_order ADD COLUMN test_order_yn char(1) NOT NULL DEFAULT 'N';
ALTER TABLE tb_order ADD CONSTRAINT tb_order_test_order_yn_ck CHECK (test_order_yn IN ('Y', 'N'));
ALTER TABLE tb_order ADD CONSTRAINT tb_order_expected_cook_minutes_ck
    CHECK (expected_cook_minutes BETWEEN 10 AND 60);
DROP INDEX idx_tb_order_store_id;
CREATE INDEX idx_tb_order_store_id_order_status ON tb_order (store_id, order_status);

COMMENT ON COLUMN tb_order.paid_at IS '결제 완료 일시 — 사장님 화면의 접수 시각·대기 시간 기준. 결제 전이면 NULL';
COMMENT ON COLUMN tb_order.accepted_at IS '가게 수락 일시 — 조리 시작 시각과 같다. 수락 전이면 NULL';
COMMENT ON COLUMN tb_order.completed_at IS '조리 완료 일시 — 완료 전이면 NULL';
COMMENT ON COLUMN tb_order.expected_cook_minutes IS '조리 예상 시간 (분) — 수락할 때 고른 10~60분(10분 단위). 수락 전이면 NULL';
COMMENT ON COLUMN tb_order.test_order_yn IS '테스트 주문 여부 — Y(사장님이 보낸 연습 주문, 결제·환불·매출에서 제외) | N(실제 주문)';
COMMENT ON COLUMN tb_order.order_status IS '주문 상태 — PAYMENT_PENDING(결제 대기) | PAID(결제 완료) | COOKING(수락, 조리 중) | COMPLETED(조리 완료) | FAILED(결제 실패) | CANCELED(취소). Java enum OrderStatus가 단일 출처';
