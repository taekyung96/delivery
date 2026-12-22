-- 운영자 조회 화면과 사장님 지난 주문의 기간 조회용 인덱스
CREATE INDEX idx_tb_user_login_history_created_at ON tb_user_login_history (created_at);
CREATE INDEX idx_tb_order_created_at ON tb_order (created_at);
CREATE INDEX idx_tb_order_store_id_paid_at ON tb_order (store_id, paid_at);
