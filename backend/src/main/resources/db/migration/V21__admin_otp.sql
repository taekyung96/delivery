-- 운영자 2차 인증 (ADR 0033)

CREATE TABLE tb_user_otp (
    user_id            bigint      NOT NULL,
    otp_secret_enc     text,
    pending_secret_enc text,
    last_used_step     bigint,
    registered_at      timestamptz,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_user_otp_pk PRIMARY KEY (user_id),
    CONSTRAINT tb_user_otp_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id)
);

COMMENT ON TABLE tb_user_otp IS '회원의 인증 앱(TOTP) 연결 — 코드 확인 때 이 행을 잠가 동시 대입을 막는다';
COMMENT ON COLUMN tb_user_otp.user_id IS '회원 ID';
COMMENT ON COLUMN tb_user_otp.otp_secret_enc IS '연결된 인증 앱의 비밀키 (AES-256-GCM 암호문). 연결 전이면 NULL';
COMMENT ON COLUMN tb_user_otp.pending_secret_enc IS '연결 중인 새 비밀키 (AES-256-GCM 암호문). 코드 확인이 끝나면 otp_secret_enc로 옮기고 NULL';
COMMENT ON COLUMN tb_user_otp.last_used_step IS '마지막으로 통과한 30초 칸 번호 — 이 칸과 그 이전 코드는 거부. 쓴 적 없으면 NULL';
COMMENT ON COLUMN tb_user_otp.registered_at IS '인증 앱을 연결한 일시. 연결 전이면 NULL';
COMMENT ON COLUMN tb_user_otp.created_at IS '생성 일시';
COMMENT ON COLUMN tb_user_otp.updated_at IS '수정 일시';

CREATE TABLE tb_user_otp_recovery_code (
    user_otp_recovery_code_id bigserial   NOT NULL,
    user_id                   bigint      NOT NULL,
    recovery_code_hash        varchar(64) NOT NULL,
    used_yn                   char(1)     NOT NULL DEFAULT 'N',
    created_at                timestamptz NOT NULL DEFAULT now(),
    updated_at                timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_user_otp_recovery_code_pk PRIMARY KEY (user_otp_recovery_code_id),
    CONSTRAINT tb_user_otp_recovery_code_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_user_otp_recovery_code_user_id_recovery_code_hash_uk UNIQUE (user_id, recovery_code_hash),
    CONSTRAINT tb_user_otp_recovery_code_used_yn_ck CHECK (used_yn IN ('Y', 'N'))
);

COMMENT ON TABLE tb_user_otp_recovery_code IS '2차 인증 복구 코드 — 코드마다 한 번만 쓴다. 인증 앱을 새로 연결하면 모두 지우고 새로 만든다';
COMMENT ON COLUMN tb_user_otp_recovery_code.user_otp_recovery_code_id IS '복구 코드 ID';
COMMENT ON COLUMN tb_user_otp_recovery_code.user_id IS '회원 ID';
COMMENT ON COLUMN tb_user_otp_recovery_code.recovery_code_hash IS '복구 코드의 HMAC-SHA256 해시 (원문은 저장하지 않는다)';
COMMENT ON COLUMN tb_user_otp_recovery_code.used_yn IS '사용 여부 — Y(이미 씀) | N(남아 있음)';
COMMENT ON COLUMN tb_user_otp_recovery_code.created_at IS '생성 일시';
COMMENT ON COLUMN tb_user_otp_recovery_code.updated_at IS '수정 일시';

INSERT INTO tb_system_setting (setting_key, setting_name, setting_description, setting_value)
VALUES ('ADMIN_OTP_ENABLED', '운영자 2차 인증', '비밀번호를 맞힌 뒤 인증 앱의 6자리 코드를 한 번 더 확인해요.', 'N');

COMMENT ON COLUMN tb_user_login_history.failure_reason IS '실패 사유 — BAD_CREDENTIALS(이메일·비밀번호 불일치) | OTP_MISMATCH(2차 인증 코드·복구 코드 불일치) | LOCK_STARTED(5번째 실패, 잠금 시작·기준점) | LOCKED(잠금 중 시도) | SUSPENDED(정지된 계정) | SOCIAL_ERROR(간편 로그인 오류) | PASSWORD_CHANGE_MISMATCH(로그인 상태에서 비밀번호 변경 API에 현재 비밀번호를 잘못 대입). 성공이면 NULL';
