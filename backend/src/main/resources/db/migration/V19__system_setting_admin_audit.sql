-- 시스템 설정과 운영자 작업 기록 (ADR 0031)

CREATE TABLE tb_system_setting (
    setting_key         varchar(50)  NOT NULL,
    setting_name        varchar(50)  NOT NULL,
    setting_description varchar(200) NOT NULL,
    setting_value       varchar(200) NOT NULL,
    updated_by_user_id  bigint,
    created_at          timestamptz  NOT NULL DEFAULT now(),
    updated_at          timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_system_setting_pk PRIMARY KEY (setting_key),
    CONSTRAINT tb_system_setting_updated_by_user_id_fk FOREIGN KEY (updated_by_user_id) REFERENCES tb_user (user_id)
);

COMMENT ON TABLE tb_system_setting IS '시스템 설정 — 운영자가 화면에서 바꾸는 값. 비밀값은 두지 않는다';
COMMENT ON COLUMN tb_system_setting.setting_key IS '설정 키 (자연키) — 쓸 수 있는 키와 값 검사는 코드의 SystemSettingKey가 정한다';
COMMENT ON COLUMN tb_system_setting.setting_name IS '화면에 보이는 설정 이름';
COMMENT ON COLUMN tb_system_setting.setting_description IS '화면에 보이는 설정 설명';
COMMENT ON COLUMN tb_system_setting.setting_value IS '설정 값 (문자열. 해석은 키마다 다르다)';
COMMENT ON COLUMN tb_system_setting.updated_by_user_id IS '마지막으로 바꾼 운영자 ID — 처음 값이면 NULL';
COMMENT ON COLUMN tb_system_setting.created_at IS '생성 일시';
COMMENT ON COLUMN tb_system_setting.updated_at IS '수정 일시';

INSERT INTO tb_system_setting (setting_key, setting_name, setting_description, setting_value)
VALUES ('MAIL_DAILY_LIMIT', '하루 메일 발송 한도',
        '하루에 보낼 수 있는 캠페인 메일 수예요. 메일 회사의 제한을 넘지 않게 막아요.', '400');

CREATE TABLE tb_admin_audit_log (
    admin_audit_log_id bigserial    NOT NULL,
    admin_user_id      bigint       NOT NULL,
    audit_action       varchar(40)  NOT NULL,
    target_name        varchar(200) NOT NULL,
    audit_detail       varchar(500),
    client_ip          varchar(45)  NOT NULL,
    created_at         timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_admin_audit_log_pk PRIMARY KEY (admin_audit_log_id),
    CONSTRAINT tb_admin_audit_log_admin_user_id_fk FOREIGN KEY (admin_user_id) REFERENCES tb_user (user_id)
);
CREATE INDEX idx_tb_admin_audit_log_created_at ON tb_admin_audit_log (created_at);

COMMENT ON TABLE tb_admin_audit_log IS '운영자 작업 기록 — 추가만 하고 고치거나 지우지 않는다';
COMMENT ON COLUMN tb_admin_audit_log.admin_audit_log_id IS '작업 기록 ID';
COMMENT ON COLUMN tb_admin_audit_log.admin_user_id IS '작업한 운영자 ID';
COMMENT ON COLUMN tb_admin_audit_log.audit_action IS '작업 종류 — 코드의 AuditAction 이름 (예: OWNER_REGISTER, SETTING_CHANGE)';
COMMENT ON COLUMN tb_admin_audit_log.target_name IS '작업 대상 이름 (사장님·템플릿·캠페인·설정 이름)';
COMMENT ON COLUMN tb_admin_audit_log.audit_detail IS '작업 내용 요약 — 이메일·링크·토큰·메일 본문은 넣지 않는다. 적을 것이 없으면 NULL';
COMMENT ON COLUMN tb_admin_audit_log.client_ip IS '요청 IP 원문 (화면에는 가려서 보여 준다)';
COMMENT ON COLUMN tb_admin_audit_log.created_at IS '작업 일시';
