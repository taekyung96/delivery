-- V33 사장님 엑셀 다운로드 기록 (ADR 0048)
CREATE TABLE tb_owner_download_log (
    owner_download_log_id bigserial    NOT NULL,
    owner_user_id         bigint       NOT NULL,
    download_type         varchar(30)  NOT NULL,
    download_condition    varchar(200) NOT NULL,
    row_count             integer      NOT NULL,
    client_ip             varchar(45)  NOT NULL,
    created_at            timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_owner_download_log_pk PRIMARY KEY (owner_download_log_id),
    CONSTRAINT tb_owner_download_log_owner_user_id_fk FOREIGN KEY (owner_user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_owner_download_log_download_type_ck CHECK (download_type IN ('SALES', 'SETTLEMENT', 'ORDER_HISTORY')),
    CONSTRAINT tb_owner_download_log_row_count_ck CHECK (row_count >= 0)
);

COMMENT ON TABLE tb_owner_download_log IS '사장님 엑셀 다운로드 기록 — 추가 전용, 1년 보관';
COMMENT ON COLUMN tb_owner_download_log.owner_download_log_id IS '다운로드 기록 ID';
COMMENT ON COLUMN tb_owner_download_log.owner_user_id IS '받은 사장님 회원 ID';
COMMENT ON COLUMN tb_owner_download_log.download_type IS '받은 자료 — SALES(매출 현황) | SETTLEMENT(정산 내역) | ORDER_HISTORY(지난 주문)';
COMMENT ON COLUMN tb_owner_download_log.download_condition IS '조회 조건 — 기간·상태. 검색어는 내용 없이 있었는지만 적는다';
COMMENT ON COLUMN tb_owner_download_log.row_count IS '파일에 담긴 건수 (제목 줄 제외)';
COMMENT ON COLUMN tb_owner_download_log.client_ip IS '접속 IP';
COMMENT ON COLUMN tb_owner_download_log.created_at IS '받은 일시';
