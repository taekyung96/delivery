-- 이중 저장 방지용 멱등 키 (ADR 0021). @Idempotent가 붙은 생성 API만 기록한다
CREATE TABLE tb_idempotency_key (
    idempotency_key_id bigserial    NOT NULL,
    user_id            bigint       NOT NULL,
    idempotency_key    varchar(64)  NOT NULL,
    request_method     varchar(10)  NOT NULL,
    request_path       varchar(200) NOT NULL,
    response_status    integer,
    response_body      text,
    completed_yn       char(1)      NOT NULL DEFAULT 'N',
    created_at         timestamptz  NOT NULL DEFAULT now(),
    updated_at         timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_idempotency_key_pk PRIMARY KEY (idempotency_key_id),
    CONSTRAINT tb_idempotency_key_user_id_idempotency_key_uk UNIQUE (user_id, idempotency_key),
    CONSTRAINT tb_idempotency_key_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_idempotency_key_completed_yn_ck CHECK (completed_yn IN ('Y', 'N'))
);

COMMENT ON TABLE tb_idempotency_key IS '멱등 키 — 같은 키로 다시 온 생성 요청에 처음 결과를 그대로 돌려줘 이중 저장을 막는다 (ADR 0021). 24시간 지난 행은 예약 작업으로 정리 예정';
COMMENT ON COLUMN tb_idempotency_key.idempotency_key_id IS '멱등 키 ID';
COMMENT ON COLUMN tb_idempotency_key.user_id IS '요청한 회원 ID — 키는 회원별로 구분한다';
COMMENT ON COLUMN tb_idempotency_key.idempotency_key IS '화면이 보낸 Idempotency-Key 헤더 값 (UUID 등, 8~64자)';
COMMENT ON COLUMN tb_idempotency_key.request_method IS '요청 메서드 (POST 등)';
COMMENT ON COLUMN tb_idempotency_key.request_path IS '요청 경로 — 다른 API에 같은 키를 쓰면 처리 중으로 보지 않고 거부하는 데 쓴다';
COMMENT ON COLUMN tb_idempotency_key.response_status IS '처음 처리 결과의 HTTP 상태 — 완료 전이면 NULL';
COMMENT ON COLUMN tb_idempotency_key.response_body IS '처음 처리 결과의 응답 본문(JSON) — 재요청에 그대로 돌려준다. 완료 전이면 NULL';
COMMENT ON COLUMN tb_idempotency_key.completed_yn IS '처리 완료 여부 — N(처리 중) | Y(완료, 재요청은 저장된 응답 반환). 실패한 요청은 행을 지운다';
COMMENT ON COLUMN tb_idempotency_key.created_at IS '처음 요청 일시';
COMMENT ON COLUMN tb_idempotency_key.updated_at IS '완료 처리 일시';
