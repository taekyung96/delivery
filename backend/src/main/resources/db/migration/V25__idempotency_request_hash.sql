-- V25 멱등 키에 요청 내용 비교용 해시 추가 (ADR 0021 "남은 일")
ALTER TABLE tb_idempotency_key ADD COLUMN request_hash varchar(64);

COMMENT ON COLUMN tb_idempotency_key.request_hash IS '요청 내용(쿼리 문자열 + 본문)의 SHA-256 16진수 — 같은 키를 다른 내용에 쓰면 거부하는 데 쓴다. V25 이전 행과 파일 업로드 요청은 NULL';
