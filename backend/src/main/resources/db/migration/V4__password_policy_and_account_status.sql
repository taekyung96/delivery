-- V4: 비밀번호 변경 강제·90일 만료, 계정 정지, 토큰 즉시 무효화, 비밀번호 재사용 금지 (Task 2, A1~A4)
-- 기준: .notes/2026-12-17-login-security.md §0 S2·S3·S4, §1 D3, §2-1 A1~A4
-- V1~V3는 적용·커밋된 파일이라 수정하지 않는다 (체크섬 보존).

-- =========================================================
-- tb_user: 계정 상태(A1), Access 토큰 즉시 무효화 기준 시각(A2)
-- =========================================================
ALTER TABLE tb_user
    ADD COLUMN user_status            varchar(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN credentials_changed_at timestamptz;

ALTER TABLE tb_user
    ADD CONSTRAINT tb_user_user_status_ck CHECK (user_status IN ('ACTIVE', 'SUSPENDED'));

-- 기존 회원은 마지막 비밀번호 변경 일시를 토큰 무효화 기준 시각으로도 본다
UPDATE tb_user SET credentials_changed_at = password_changed_at;

COMMENT ON COLUMN tb_user.user_status IS '계정 상태 — ACTIVE(정상) | SUSPENDED(정지, 운영자가 사장님 계정을 정지함)';
COMMENT ON COLUMN tb_user.credentials_changed_at IS 'Access 토큰 즉시 무효화 기준 시각 — 비밀번호 변경·계정 정지 때 갱신. 토큰 발급 시각(iat)이 이보다 이르면 그 토큰은 더 이상 유효하지 않음 (A2)';

-- =========================================================
-- 비밀번호 변경 이력 (A3, 최근 비밀번호 재사용 금지)
-- =========================================================
CREATE TABLE tb_user_password_history (
    password_history_id bigserial    NOT NULL,
    user_id              bigint       NOT NULL,
    user_password        varchar(100) NOT NULL,
    created_at           timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_user_password_history_pk PRIMARY KEY (password_history_id),
    CONSTRAINT tb_user_password_history_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id)
);

CREATE INDEX idx_tb_user_password_history_user_id_created_at
    ON tb_user_password_history (user_id, created_at);

-- 기존 비밀번호 보유 회원은 현재 비밀번호를 이력 1건으로 백필한다 (최근 재사용 검사의 시작점)
INSERT INTO tb_user_password_history (user_id, user_password, created_at)
SELECT user_id, user_password, coalesce(password_changed_at, created_at)
FROM tb_user
WHERE user_password IS NOT NULL;

COMMENT ON TABLE tb_user_password_history IS '비밀번호 변경 이력 — 추가 전용(append-only) 로그라 수정하지 않는다. 최근 3개 재사용 금지(A3) 계산에 쓴다. updated_at 없음';
COMMENT ON COLUMN tb_user_password_history.password_history_id IS '비밀번호 이력 ID';
COMMENT ON COLUMN tb_user_password_history.user_id IS '회원 ID';
COMMENT ON COLUMN tb_user_password_history.user_password IS 'BCrypt 해시 — 그 시점에 쓰던 비밀번호(원문 아님)';
COMMENT ON COLUMN tb_user_password_history.created_at IS '비밀번호를 설정한 일시';

-- =========================================================
-- 로그인 이력 실패 사유 코멘트 재정비 — V3가 LOCK_STARTED 값을 추가했는데 코멘트가 따라가지 못했다
-- =========================================================
COMMENT ON COLUMN tb_user_login_history.failure_reason IS '실패 사유 — BAD_CREDENTIALS(이메일·비밀번호 불일치) | LOCK_STARTED(5번째 실패, 잠금 시작·기준점) | LOCKED(잠금 중 시도) | SOCIAL_ERROR(간편 로그인 오류). 성공이면 NULL';
