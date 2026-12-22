-- 공지·이벤트 (ADR 0032)

CREATE TABLE tb_notice (
    notice_id                  bigserial    NOT NULL,
    notice_type                varchar(20)  NOT NULL,
    notice_audience            varchar(20)  NOT NULL,
    notice_title               varchar(100) NOT NULL,
    body_html                  text         NOT NULL,
    starts_at                  timestamptz  NOT NULL,
    ends_at                    timestamptz  NOT NULL,
    popup_yn                   char(1)      NOT NULL,
    important_yn               char(1)      NOT NULL,
    image_attach_file_group_id bigint,
    created_by_user_id         bigint       NOT NULL,
    version                    bigint       NOT NULL DEFAULT 0,
    use_yn                     char(1)      NOT NULL DEFAULT 'Y',
    created_at                 timestamptz  NOT NULL DEFAULT now(),
    updated_at                 timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_notice_pk PRIMARY KEY (notice_id),
    CONSTRAINT tb_notice_image_attach_file_group_id_fk FOREIGN KEY (image_attach_file_group_id)
        REFERENCES tb_attach_file_group (attach_file_group_id),
    CONSTRAINT tb_notice_created_by_user_id_fk FOREIGN KEY (created_by_user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_notice_notice_type_ck CHECK (notice_type IN ('NOTICE', 'EVENT')),
    CONSTRAINT tb_notice_notice_audience_ck CHECK (notice_audience IN ('OWNER', 'CUSTOMER', 'ALL')),
    CONSTRAINT tb_notice_ends_at_ck CHECK (ends_at > starts_at),
    CONSTRAINT tb_notice_popup_yn_ck CHECK (popup_yn IN ('Y', 'N')),
    CONSTRAINT tb_notice_important_yn_ck CHECK (important_yn IN ('Y', 'N')),
    CONSTRAINT tb_notice_use_yn_ck CHECK (use_yn IN ('Y', 'N'))
);
CREATE INDEX idx_tb_notice_starts_at ON tb_notice (starts_at);

COMMENT ON TABLE tb_notice IS '공지·이벤트 — 상태(예정·게시 중·종료)는 저장하지 않고 게시 기간으로 정한다';
COMMENT ON COLUMN tb_notice.notice_id IS '공지 ID';
COMMENT ON COLUMN tb_notice.notice_type IS '종류 — NOTICE(공지) | EVENT(이벤트)';
COMMENT ON COLUMN tb_notice.notice_audience IS '받는 사람 — OWNER(사장님) | CUSTOMER(손님) | ALL(모두)';
COMMENT ON COLUMN tb_notice.notice_title IS '제목';
COMMENT ON COLUMN tb_notice.body_html IS '본문 HTML — 저장할 때 서버에서 정화한 값';
COMMENT ON COLUMN tb_notice.starts_at IS '게시 시작 일시 (이 시각 포함)';
COMMENT ON COLUMN tb_notice.ends_at IS '게시 끝 일시 (이 시각 제외)';
COMMENT ON COLUMN tb_notice.popup_yn IS '로그인하면 모달로 띄울지 여부 (Y/N)';
COMMENT ON COLUMN tb_notice.important_yn IS '중요 공지 여부 (Y/N) — 모달에서 먼저 보여 준다';
COMMENT ON COLUMN tb_notice.image_attach_file_group_id IS '사진 첨부파일 그룹 ID — 사진이 없으면 NULL';
COMMENT ON COLUMN tb_notice.created_by_user_id IS '작성한 운영자 ID';
COMMENT ON COLUMN tb_notice.version IS '낙관적 락 버전 — 동시에 고치면 늦은 저장을 거부한다';
COMMENT ON COLUMN tb_notice.use_yn IS '사용 여부 (Y/N) — 삭제하면 N';
COMMENT ON COLUMN tb_notice.created_at IS '생성 일시';
COMMENT ON COLUMN tb_notice.updated_at IS '수정 일시';
