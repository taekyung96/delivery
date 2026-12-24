-- V31 운영자 접속 IP 제한 (ADR 0045)
CREATE TABLE tb_admin_allowed_ip (
    admin_allowed_ip_id bigserial   NOT NULL,
    allowed_ip          varchar(50) NOT NULL,
    allowed_ip_memo     varchar(30) NOT NULL,
    created_by_user_id  bigint      NOT NULL,
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_admin_allowed_ip_pk PRIMARY KEY (admin_allowed_ip_id),
    CONSTRAINT tb_admin_allowed_ip_allowed_ip_uk UNIQUE (allowed_ip),
    CONSTRAINT tb_admin_allowed_ip_created_by_user_id_fk FOREIGN KEY (created_by_user_id) REFERENCES tb_user (user_id)
);

COMMENT ON TABLE tb_admin_allowed_ip IS '운영자 페이지에 접속할 수 있는 IP — 설정 ADMIN_IP_RESTRICTED가 Y일 때만 쓴다';
COMMENT ON COLUMN tb_admin_allowed_ip.admin_allowed_ip_id IS '허용 IP ID';
COMMENT ON COLUMN tb_admin_allowed_ip.allowed_ip IS 'IP 하나(203.0.113.7) 또는 대역(203.0.113.0/24). 대역은 시작 주소로 저장';
COMMENT ON COLUMN tb_admin_allowed_ip.allowed_ip_memo IS '메모 — 어디의 IP인지 (예: 사무실)';
COMMENT ON COLUMN tb_admin_allowed_ip.created_by_user_id IS '추가한 운영자 회원 ID';
COMMENT ON COLUMN tb_admin_allowed_ip.created_at IS '추가 일시';
COMMENT ON COLUMN tb_admin_allowed_ip.updated_at IS '수정 일시';

INSERT INTO tb_system_setting (setting_key, setting_name, setting_description, setting_value)
VALUES ('ADMIN_IP_RESTRICTED', '접속 IP 제한', '허용한 IP에서만 운영자 페이지에 로그인하고 쓸 수 있어요.', 'N');

-- 접속 IP 관리도 숨길 수 없다 — 제한이 켜진 채 숨기면 끌 화면이 없어진다
ALTER TABLE tb_admin_menu DROP CONSTRAINT tb_admin_menu_menu_code_ck;
ALTER TABLE tb_admin_menu ADD CONSTRAINT tb_admin_menu_menu_code_ck
    CHECK (menu_code NOT IN ('STAFF', 'SETTING', 'IP_ACCESS') OR use_yn = 'Y');

INSERT INTO tb_admin_menu (menu_code, menu_group_code, menu_name, menu_description, display_order, master_only_yn)
SELECT 'IP_ACCESS', 'RECORD', '접속 IP 관리', '마스터만', max(display_order) + 1, 'Y'
FROM tb_admin_menu WHERE menu_group_code = 'RECORD';

COMMENT ON COLUMN tb_user_login_history.failure_reason IS '실패 사유 — BAD_CREDENTIALS(이메일·비밀번호 불일치) | OTP_MISMATCH(2차 인증 코드·복구 코드 불일치) | LOCK_STARTED(5번째 실패, 잠금 시작·기준점) | LOCKED(잠금 중 시도) | SUSPENDED(정지된 계정) | IP_BLOCKED(비밀번호는 맞지만 허용하지 않은 IP) | SOCIAL_ERROR(간편 로그인 오류) | PASSWORD_CHANGE_MISMATCH(로그인 상태에서 비밀번호 변경 API에 현재 비밀번호를 잘못 대입). 성공이면 NULL';
