-- V3: 로그인 보안 — 로그인 이력(잠금 계산 기준), 비밀번호 설정 토큰, tb_user 비밀번호 관련 컬럼
-- 기준: .notes/2026-12-17-login-security.md Task 1 (§0 S1·S4·S5, §1 D1·D2·D6, §2)
-- V1·V2는 적용·커밋된 파일이라 수정하지 않는다 (체크섬 보존).

-- =========================================================
-- tb_user 컬럼 추가
-- =========================================================
ALTER TABLE tb_user
    ADD COLUMN last_login_at               timestamptz,
    ADD COLUMN password_changed_at         timestamptz,
    ADD COLUMN password_change_required_yn char(1) NOT NULL DEFAULT 'N';

ALTER TABLE tb_user
    ADD CONSTRAINT tb_user_password_change_required_yn_ck CHECK (password_change_required_yn IN ('Y', 'N'));

-- 기존 비밀번호 계정은 가입 일시를 마지막 비밀번호 변경 일시로 본다
UPDATE tb_user SET password_changed_at = created_at WHERE user_password IS NOT NULL;

COMMENT ON COLUMN tb_user.last_login_at IS '마지막 로그인 성공 일시';
COMMENT ON COLUMN tb_user.password_changed_at IS '비밀번호를 마지막으로 정한 일시 — 기존 비밀번호 계정은 가입 일시로 채움';
COMMENT ON COLUMN tb_user.password_change_required_yn IS '다음 로그인 때 비밀번호 변경 필수 여부 — Y(필수, 운영자 초기 비밀번호 등) | N';

-- =========================================================
-- 로그인 이력 (S1·S5, 잠금 계산 기준 D1)
-- =========================================================
CREATE TABLE tb_user_login_history (
    login_history_id bigserial   NOT NULL,
    user_id           bigint,
    user_email_hash   varchar(64),
    login_type        varchar(20) NOT NULL,
    success_yn        char(1)     NOT NULL,
    failure_reason    varchar(30),
    client_ip         varchar(45) NOT NULL,
    user_agent        varchar(500),
    created_at        timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_user_login_history_pk PRIMARY KEY (login_history_id),
    CONSTRAINT tb_user_login_history_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_user_login_history_login_type_ck CHECK (login_type IN ('EMAIL', 'KAKAO', 'NAVER', 'GOOGLE')),
    CONSTRAINT tb_user_login_history_success_yn_ck CHECK (success_yn IN ('Y', 'N'))
);

CREATE INDEX idx_tb_user_login_history_user_email_hash_created_at
    ON tb_user_login_history (user_email_hash, created_at);
CREATE INDEX idx_tb_user_login_history_user_id_created_at
    ON tb_user_login_history (user_id, created_at);

COMMENT ON TABLE tb_user_login_history IS '로그인 시도 이력 — 성공·실패를 모두 남기는 추가 전용(append-only) 로그라 수정하지 않는다. updated_at 없음';
COMMENT ON COLUMN tb_user_login_history.login_history_id IS '로그인 이력 ID';
COMMENT ON COLUMN tb_user_login_history.user_id IS '회원 ID — 모르는 이메일로 시도했으면 NULL';
COMMENT ON COLUMN tb_user_login_history.user_email_hash IS '이메일 로그인 시도의 이메일 HMAC-SHA256 해시 — 5회 연속 실패 잠금 계산 기준. 간편 로그인은 NULL';
COMMENT ON COLUMN tb_user_login_history.login_type IS '로그인 방식 — EMAIL(이메일) | KAKAO | NAVER | GOOGLE';
COMMENT ON COLUMN tb_user_login_history.success_yn IS '성공 여부 — Y(성공) | N(실패)';
COMMENT ON COLUMN tb_user_login_history.failure_reason IS '실패 사유 — BAD_CREDENTIALS(이메일·비밀번호 불일치) | LOCKED(잠금 중 시도) | SOCIAL_ERROR(간편 로그인 오류). 성공이면 NULL';
COMMENT ON COLUMN tb_user_login_history.client_ip IS '요청 IP — IPv6 포함. 프록시 뒤에서는 X-Forwarded-For가 반영된 값(forward-headers-strategy: framework)';
COMMENT ON COLUMN tb_user_login_history.user_agent IS '요청 User-Agent — 500자 넘으면 자름';
COMMENT ON COLUMN tb_user_login_history.created_at IS '시도 일시';

-- =========================================================
-- 비밀번호 설정 토큰 (S6) — 이번 작업은 테이블만, 발급·검증 로직은 Task 3
-- =========================================================
CREATE TABLE tb_password_setup_token (
    password_setup_token_id bigserial   NOT NULL,
    user_id                 bigint      NOT NULL,
    token_hash               varchar(64) NOT NULL,
    expires_at               timestamptz NOT NULL,
    used_yn                  char(1)     NOT NULL DEFAULT 'N',
    created_at               timestamptz NOT NULL DEFAULT now(),
    updated_at               timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_password_setup_token_pk PRIMARY KEY (password_setup_token_id),
    CONSTRAINT tb_password_setup_token_token_hash_uk UNIQUE (token_hash),
    CONSTRAINT tb_password_setup_token_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_password_setup_token_used_yn_ck CHECK (used_yn IN ('Y', 'N'))
);

COMMENT ON TABLE tb_password_setup_token IS '비밀번호 설정 링크 토큰 — 1회용·24시간 유효(S6). 토큰 원문은 메일 링크에만 담고 저장은 해시만 한다';
COMMENT ON COLUMN tb_password_setup_token.password_setup_token_id IS '비밀번호 설정 토큰 ID';
COMMENT ON COLUMN tb_password_setup_token.user_id IS '회원 ID';
COMMENT ON COLUMN tb_password_setup_token.token_hash IS '토큰 SHA-256 해시 — 원문은 저장하지 않음';
COMMENT ON COLUMN tb_password_setup_token.expires_at IS '만료 일시 — 발급 + 24시간';
COMMENT ON COLUMN tb_password_setup_token.used_yn IS '사용 여부 — Y(사용함, 재사용 불가) | N. 새로 발급하면 그 회원의 이전 미사용 토큰도 모두 Y로 바뀐다';
COMMENT ON COLUMN tb_password_setup_token.created_at IS '발급 일시';
COMMENT ON COLUMN tb_password_setup_token.updated_at IS '수정 일시';
