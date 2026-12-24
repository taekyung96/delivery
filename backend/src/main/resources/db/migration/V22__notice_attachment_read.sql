-- 공지 첨부파일 · 읽음 표시 (ADR 0034)

-- 로그인 없이 볼 수 있는 묶음(사진)과 아닌 묶음(공지 첨부)을 나눈다. 지금까지의 묶음은 모두 사진이라 'Y'다
ALTER TABLE tb_attach_file_group
    ADD COLUMN public_yn char(1) NOT NULL DEFAULT 'Y';
ALTER TABLE tb_attach_file_group
    ADD CONSTRAINT tb_attach_file_group_public_yn_ck CHECK (public_yn IN ('Y', 'N'));
COMMENT ON COLUMN tb_attach_file_group.public_yn IS '로그인 없이 볼 수 있는지 (Y/N) — Y: 가게·메뉴·공지 사진, N: 공지 첨부파일';

ALTER TABLE tb_notice
    ADD COLUMN attach_file_group_id bigint;
ALTER TABLE tb_notice
    ADD CONSTRAINT tb_notice_attach_file_group_id_fk FOREIGN KEY (attach_file_group_id)
        REFERENCES tb_attach_file_group (attach_file_group_id);
COMMENT ON COLUMN tb_notice.attach_file_group_id IS '첨부파일 그룹 ID — 첨부한 적이 없으면 NULL';

CREATE TABLE tb_notice_read (
    notice_id bigint      NOT NULL,
    user_id   bigint      NOT NULL,
    read_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_notice_read_pk PRIMARY KEY (notice_id, user_id),
    CONSTRAINT tb_notice_read_notice_id_fk FOREIGN KEY (notice_id) REFERENCES tb_notice (notice_id),
    CONSTRAINT tb_notice_read_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id)
);
CREATE INDEX idx_tb_notice_read_user_id ON tb_notice_read (user_id);

COMMENT ON TABLE tb_notice_read IS '공지 읽음 — 사용자가 공지 내용을 처음 본 기록. 추가만 하고 수정하지 않아 updated_at 없음';
COMMENT ON COLUMN tb_notice_read.notice_id IS '공지 ID';
COMMENT ON COLUMN tb_notice_read.user_id IS '읽은 회원 ID';
COMMENT ON COLUMN tb_notice_read.read_at IS '처음 읽은 일시';
