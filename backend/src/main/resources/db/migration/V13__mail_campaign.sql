-- V13: 캠페인용 템플릿, 메일 캠페인과 받는 사람, 캠페인 발송 이력 (ADR 0026)

ALTER TABLE tb_mail_template ADD COLUMN template_type varchar(20) NOT NULL DEFAULT 'SYSTEM';
ALTER TABLE tb_mail_template ADD CONSTRAINT tb_mail_template_template_type_ck CHECK (template_type IN ('SYSTEM', 'CAMPAIGN'));
ALTER TABLE tb_mail_template ADD COLUMN last_variable_no integer NOT NULL DEFAULT 0;
COMMENT ON COLUMN tb_mail_template.template_type IS '템플릿 구분 — SYSTEM(기능이 자동 발송) | CAMPAIGN(운영자가 만든 캠페인용)';
COMMENT ON COLUMN tb_mail_template.last_variable_no IS '지금까지 쓴 치환문자 번호(v1, v2…)의 최댓값 — 지운 번호를 다시 쓰지 않는다';

CREATE TABLE tb_mail_template_variable (
    template_code  varchar(50)  NOT NULL,
    variable_key   varchar(40)  NOT NULL,
    variable_label varchar(30)  NOT NULL,
    sample_value   varchar(100) NOT NULL,
    required_yn    char(1)      NOT NULL,
    default_value  varchar(100),
    sort_order     integer      NOT NULL,
    created_at     timestamptz  NOT NULL DEFAULT now(),
    updated_at     timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_mail_template_variable_pk PRIMARY KEY (template_code, variable_key),
    CONSTRAINT tb_mail_template_variable_label_uk UNIQUE (template_code, variable_label),
    CONSTRAINT tb_mail_template_variable_template_code_fk FOREIGN KEY (template_code) REFERENCES tb_mail_template (template_code),
    CONSTRAINT tb_mail_template_variable_required_yn_ck CHECK (required_yn IN ('Y', 'N'))
);
COMMENT ON TABLE tb_mail_template_variable IS '캠페인용 템플릿의 치환문자 (기본 제공 이름은 담지 않는다)';
COMMENT ON COLUMN tb_mail_template_variable.template_code IS '템플릿 코드';
COMMENT ON COLUMN tb_mail_template_variable.variable_key IS '본문에 {key}로 쓰는 이름 — storeName 또는 v1, v2…';
COMMENT ON COLUMN tb_mail_template_variable.variable_label IS '화면·명단 엑셀 열 이름';
COMMENT ON COLUMN tb_mail_template_variable.sample_value IS '미리보기에 넣는 예시 값';
COMMENT ON COLUMN tb_mail_template_variable.required_yn IS '필수 여부 — Y(값이 없으면 보내지 않음) | N(기본값 사용)';
COMMENT ON COLUMN tb_mail_template_variable.default_value IS '필수가 아닐 때 값이 비면 넣는 글자';
COMMENT ON COLUMN tb_mail_template_variable.sort_order IS '화면·엑셀 표시 순서';
COMMENT ON COLUMN tb_mail_template_variable.created_at IS '생성 일시';
COMMENT ON COLUMN tb_mail_template_variable.updated_at IS '수정 일시';

CREATE TABLE tb_mail_campaign (
    mail_campaign_id     bigserial    NOT NULL,
    campaign_name        varchar(100) NOT NULL,
    template_code        varchar(50)  NOT NULL,
    subject              varchar(200) NOT NULL,
    body_html            text         NOT NULL,
    body_text            text         NOT NULL,
    variables_json       text         NOT NULL,
    recipient_source     varchar(20),
    owner_filter         varchar(20),
    common_values_enc    text,
    upload_file_name_enc text,
    campaign_status      varchar(20)  NOT NULL,
    created_by_user_id   bigint       NOT NULL,
    started_at           timestamptz,
    completed_at         timestamptz,
    version              bigint       NOT NULL DEFAULT 0,
    created_at           timestamptz  NOT NULL DEFAULT now(),
    updated_at           timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_mail_campaign_pk PRIMARY KEY (mail_campaign_id),
    CONSTRAINT tb_mail_campaign_template_code_fk FOREIGN KEY (template_code) REFERENCES tb_mail_template (template_code),
    CONSTRAINT tb_mail_campaign_created_by_user_id_fk FOREIGN KEY (created_by_user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_mail_campaign_recipient_source_ck CHECK (recipient_source IN ('OWNER', 'UPLOAD')),
    CONSTRAINT tb_mail_campaign_owner_filter_ck CHECK (owner_filter IN ('ALL', 'ACTIVE', 'PENDING')),
    CONSTRAINT tb_mail_campaign_campaign_status_ck CHECK (campaign_status IN ('DRAFT', 'SENDING', 'DONE'))
);
CREATE INDEX idx_tb_mail_campaign_campaign_status ON tb_mail_campaign (campaign_status);
COMMENT ON TABLE tb_mail_campaign IS '메일 캠페인 — 템플릿 내용을 복사해 여러 사람에게 보내는 작업';
COMMENT ON COLUMN tb_mail_campaign.mail_campaign_id IS '캠페인 ID';
COMMENT ON COLUMN tb_mail_campaign.campaign_name IS '운영자가 보는 캠페인 이름';
COMMENT ON COLUMN tb_mail_campaign.template_code IS '내용을 복사해 온 템플릿';
COMMENT ON COLUMN tb_mail_campaign.subject IS '메일 제목 (이 캠페인의 사본)';
COMMENT ON COLUMN tb_mail_campaign.body_html IS 'HTML 본문 (이 캠페인의 사본)';
COMMENT ON COLUMN tb_mail_campaign.body_text IS '텍스트 본문';
COMMENT ON COLUMN tb_mail_campaign.variables_json IS '템플릿을 고른 순간의 치환문자 사본 (JSON)';
COMMENT ON COLUMN tb_mail_campaign.recipient_source IS '받는 사람 출처 — OWNER(사장님 회원) | UPLOAD(명단 파일), 고르기 전 NULL';
COMMENT ON COLUMN tb_mail_campaign.owner_filter IS '회원 발송 대상 — ALL(전체) | ACTIVE(사용 중) | PENDING(비밀번호 설정 전)';
COMMENT ON COLUMN tb_mail_campaign.common_values_enc IS '회원 발송에서 모두에게 넣는 치환 값 JSON — AES-256-GCM 암호화';
COMMENT ON COLUMN tb_mail_campaign.upload_file_name_enc IS '올린 명단 파일 이름 — AES-256-GCM 암호화';
COMMENT ON COLUMN tb_mail_campaign.campaign_status IS '상태 — DRAFT(작성 중) | SENDING(보내는 중) | DONE(완료)';
COMMENT ON COLUMN tb_mail_campaign.created_by_user_id IS '만든 운영자';
COMMENT ON COLUMN tb_mail_campaign.started_at IS '보내기 시작 일시';
COMMENT ON COLUMN tb_mail_campaign.completed_at IS '발송 완료 일시';
COMMENT ON COLUMN tb_mail_campaign.version IS '낙관적 락 버전';
COMMENT ON COLUMN tb_mail_campaign.created_at IS '생성 일시';
COMMENT ON COLUMN tb_mail_campaign.updated_at IS '수정 일시';

CREATE TABLE tb_mail_campaign_recipient (
    mail_campaign_recipient_id bigserial    NOT NULL,
    mail_campaign_id           bigint       NOT NULL,
    row_no                     integer      NOT NULL,
    user_id                    bigint,
    recipient_name             varchar(50),
    recipient_email_enc        text         NOT NULL,
    recipient_email_hash       varchar(64)  NOT NULL,
    values_enc                 text         NOT NULL,
    recipient_status           varchar(20)  NOT NULL,
    exclude_reason             varchar(30),
    exclude_variable_key       varchar(40),
    failure_reason             varchar(100),
    claimed_at                 timestamptz,
    sent_at                    timestamptz,
    created_at                 timestamptz  NOT NULL DEFAULT now(),
    updated_at                 timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_mail_campaign_recipient_pk PRIMARY KEY (mail_campaign_recipient_id),
    CONSTRAINT tb_mail_campaign_recipient_mail_campaign_id_fk FOREIGN KEY (mail_campaign_id) REFERENCES tb_mail_campaign (mail_campaign_id),
    CONSTRAINT tb_mail_campaign_recipient_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_mail_campaign_recipient_recipient_status_ck CHECK (recipient_status IN ('READY', 'EXCLUDED', 'SENDING', 'SENT', 'FAILED')),
    CONSTRAINT tb_mail_campaign_recipient_exclude_reason_ck CHECK (exclude_reason IN ('INVALID_EMAIL', 'MISSING_VALUE', 'INVALID_VALUE', 'DUPLICATE_EMAIL', 'SUSPENDED'))
);
CREATE INDEX idx_tb_mail_campaign_recipient_mail_campaign_id ON tb_mail_campaign_recipient (mail_campaign_id, row_no);
CREATE UNIQUE INDEX tb_mail_campaign_recipient_email_uk ON tb_mail_campaign_recipient (mail_campaign_id, recipient_email_hash)
    WHERE recipient_status <> 'EXCLUDED';
CREATE INDEX idx_tb_mail_campaign_recipient_pending ON tb_mail_campaign_recipient (recipient_status, mail_campaign_recipient_id)
    WHERE recipient_status IN ('READY', 'SENDING');
COMMENT ON TABLE tb_mail_campaign_recipient IS '캠페인 받는 사람 — 한 사람(명단 한 줄)에 한 행';
COMMENT ON COLUMN tb_mail_campaign_recipient.mail_campaign_recipient_id IS '받는 사람 ID';
COMMENT ON COLUMN tb_mail_campaign_recipient.mail_campaign_id IS '캠페인 ID';
COMMENT ON COLUMN tb_mail_campaign_recipient.row_no IS '명단 파일의 줄 번호 (회원 발송은 순번)';
COMMENT ON COLUMN tb_mail_campaign_recipient.user_id IS '회원 발송이면 회원 ID, 명단이면 NULL';
COMMENT ON COLUMN tb_mail_campaign_recipient.recipient_name IS '받는 사람 이름';
COMMENT ON COLUMN tb_mail_campaign_recipient.recipient_email_enc IS '받는 주소 — AES-256-GCM 암호화';
COMMENT ON COLUMN tb_mail_campaign_recipient.recipient_email_hash IS '받는 주소 — 검색용 HMAC-SHA256';
COMMENT ON COLUMN tb_mail_campaign_recipient.values_enc IS '치환 값 JSON — AES-256-GCM 암호화';
COMMENT ON COLUMN tb_mail_campaign_recipient.recipient_status IS '상태 — READY(대기) | EXCLUDED(제외) | SENDING(보내는 중) | SENT(보냄) | FAILED(실패)';
COMMENT ON COLUMN tb_mail_campaign_recipient.exclude_reason IS '제외 이유 — INVALID_EMAIL | MISSING_VALUE | INVALID_VALUE | DUPLICATE_EMAIL | SUSPENDED';
COMMENT ON COLUMN tb_mail_campaign_recipient.exclude_variable_key IS '값이 없거나 잘못된 치환문자 key';
COMMENT ON COLUMN tb_mail_campaign_recipient.failure_reason IS '실패 이유 — 예외 클래스명, MAIL_DISABLED, UNKNOWN_RESULT';
COMMENT ON COLUMN tb_mail_campaign_recipient.claimed_at IS '발송 작업이 가져간 일시';
COMMENT ON COLUMN tb_mail_campaign_recipient.sent_at IS '발송 결과를 기록한 일시';
COMMENT ON COLUMN tb_mail_campaign_recipient.created_at IS '생성 일시';
COMMENT ON COLUMN tb_mail_campaign_recipient.updated_at IS '수정 일시';

ALTER TABLE tb_mail_send_history ALTER COLUMN user_id DROP NOT NULL;
ALTER TABLE tb_mail_send_history ALTER COLUMN template_code DROP NOT NULL;
ALTER TABLE tb_mail_send_history ADD COLUMN mail_campaign_id bigint;
ALTER TABLE tb_mail_send_history ADD COLUMN campaign_name varchar(100);
ALTER TABLE tb_mail_send_history ADD COLUMN recipient_name varchar(50);
ALTER TABLE tb_mail_send_history ADD COLUMN recipient_email_hash varchar(64);
ALTER TABLE tb_mail_send_history ADD CONSTRAINT tb_mail_send_history_mail_campaign_id_fk
    FOREIGN KEY (mail_campaign_id) REFERENCES tb_mail_campaign (mail_campaign_id);
CREATE INDEX idx_tb_mail_send_history_mail_campaign_id ON tb_mail_send_history (mail_campaign_id);
CREATE INDEX idx_tb_mail_send_history_recipient_email_hash ON tb_mail_send_history (recipient_email_hash);
COMMENT ON COLUMN tb_mail_send_history.user_id IS '수신 회원 ID — 회원이 아닌 명단 발송은 NULL';
COMMENT ON COLUMN tb_mail_send_history.template_code IS '보낸 템플릿 코드 — 저장 전 템플릿 테스트는 NULL';
COMMENT ON COLUMN tb_mail_send_history.mail_campaign_id IS '캠페인 ID — 캠페인 발송이 아니거나 캠페인을 지웠으면 NULL';
COMMENT ON COLUMN tb_mail_send_history.campaign_name IS '보낸 시점의 캠페인 이름';
COMMENT ON COLUMN tb_mail_send_history.recipient_name IS '받는 사람 이름 — 회원이 아닐 때 표시';
COMMENT ON COLUMN tb_mail_send_history.recipient_email_hash IS '받는 주소 — 검색용 HMAC-SHA256';
