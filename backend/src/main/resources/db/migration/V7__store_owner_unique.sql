-- V7: 사장님 1명당 가게 1개 (D2). UK 인덱스가 owner_user_id 조회도 맡으므로 기존 일반 인덱스는 지운다.
-- V1~V6는 적용·커밋된 파일이라 수정하지 않는다.

ALTER TABLE tb_store ADD CONSTRAINT tb_store_owner_user_id_uk UNIQUE (owner_user_id);
DROP INDEX idx_tb_store_owner_user_id;

COMMENT ON COLUMN tb_store.owner_user_id IS '사장님 사용자 ID — 사장님 1명당 가게 1개 (UK)';
