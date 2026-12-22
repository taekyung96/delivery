-- 운영자 자동 로그아웃 · 비밀번호 90일 적용 시점 (ADR 0035)

-- 이미 있던 토큰의 last_active_at은 적용 시각이 된다
ALTER TABLE tb_refresh_token
    ADD COLUMN last_active_at      timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN password_expired_yn char(1)     NOT NULL DEFAULT 'N',
    ADD CONSTRAINT tb_refresh_token_password_expired_yn_ck CHECK (password_expired_yn IN ('Y', 'N'));

COMMENT ON COLUMN tb_refresh_token.last_active_at IS '이 로그인에서 마지막으로 화면을 사용한 일시 — 로그인할 때 정하고 재발급해도 그대로 옮긴다. 운영자 자동 로그아웃의 기준';
COMMENT ON COLUMN tb_refresh_token.password_expired_yn IS '로그인할 때 비밀번호 90일이 지나 있었는지 — Y(바꿀 때까지 막음, 재발급해도 유지) | N(안 막음)';

INSERT INTO tb_system_setting (setting_key, setting_name, setting_description, setting_value)
VALUES ('ADMIN_IDLE_MINUTES', '자동 로그아웃 시간',
        '운영자가 이 시간 동안 아무것도 하지 않으면 로그아웃해요. 10분에서 480분까지 정할 수 있어요.', '60');
