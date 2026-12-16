-- V5: 메일 템플릿·발송 이력, 사장님 비밀번호 설정 안내 메일 초기 템플릿 (Task 3)
-- 기준: .notes/2026-12-17-login-security.md §0 S6, §1 D4·D5, §4(V5 표)
-- V1~V4는 적용·커밋된 파일이라 수정하지 않는다 (체크섬 보존).

-- =========================================================
-- 메일 템플릿 — 발송 코드는 제목·본문을 코드에 두지 않고 이 표에서 읽어 치환한다
-- =========================================================
CREATE TABLE tb_mail_template (
    template_code varchar(50)  NOT NULL,
    template_name varchar(100) NOT NULL,
    subject       varchar(200) NOT NULL,
    body_html     text         NOT NULL,
    body_text     text         NOT NULL,
    use_yn        char(1)      NOT NULL DEFAULT 'Y',
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_mail_template_pk PRIMARY KEY (template_code),
    CONSTRAINT tb_mail_template_use_yn_ck CHECK (use_yn IN ('Y', 'N'))
);

COMMENT ON TABLE tb_mail_template IS '메일 템플릿 — 발송 코드는 이 표에서 제목·본문을 읽어 치환 변수를 채운다. 운영자 화면에서 수정(5단계)';
COMMENT ON COLUMN tb_mail_template.template_code IS '템플릿 코드(자연키) — 대문자 snake_case (예: OWNER_PASSWORD_SETUP)';
COMMENT ON COLUMN tb_mail_template.template_name IS '운영자 화면에 보이는 템플릿 이름';
COMMENT ON COLUMN tb_mail_template.subject IS '메일 제목 — {userName} 등 치환 변수 포함 가능';
COMMENT ON COLUMN tb_mail_template.body_html IS 'HTML 본문 — 치환 변수 {userName}·{setupUrl}·{expiresAt}';
COMMENT ON COLUMN tb_mail_template.body_text IS '텍스트 본문 — HTML 미지원 메일 클라이언트용 대체본';
COMMENT ON COLUMN tb_mail_template.use_yn IS '사용 여부 — Y(사용) | N(미사용, 발송 시도 시 오류로 처리)';
COMMENT ON COLUMN tb_mail_template.created_at IS '생성 일시';
COMMENT ON COLUMN tb_mail_template.updated_at IS '수정 일시';

-- =========================================================
-- 메일 발송 이력 — 추가 전용(append-only) 로그. 링크·토큰 원문은 담지 않는다
-- =========================================================
CREATE TABLE tb_mail_send_history (
    mail_send_history_id bigserial    NOT NULL,
    template_code         varchar(50)  NOT NULL,
    user_id                bigint       NOT NULL,
    recipient_email_enc    text         NOT NULL,
    success_yn             char(1)      NOT NULL,
    failure_reason         varchar(100),
    sent_at                timestamptz  NOT NULL,
    created_at             timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_mail_send_history_pk PRIMARY KEY (mail_send_history_id),
    CONSTRAINT tb_mail_send_history_template_code_fk FOREIGN KEY (template_code) REFERENCES tb_mail_template (template_code),
    CONSTRAINT tb_mail_send_history_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_mail_send_history_success_yn_ck CHECK (success_yn IN ('Y', 'N'))
);

CREATE INDEX idx_tb_mail_send_history_user_id ON tb_mail_send_history (user_id);

COMMENT ON TABLE tb_mail_send_history IS '메일 발송 이력 — 추가 전용(append-only) 로그라 행을 고치지 않는다. 링크·토큰 원문은 저장하지 않는다. updated_at 없음';
COMMENT ON COLUMN tb_mail_send_history.mail_send_history_id IS '메일 발송 이력 ID';
COMMENT ON COLUMN tb_mail_send_history.template_code IS '보낸 템플릿 코드';
COMMENT ON COLUMN tb_mail_send_history.user_id IS '수신 회원 ID';
COMMENT ON COLUMN tb_mail_send_history.recipient_email_enc IS '수신 이메일 — AES-256-GCM 암호화';
COMMENT ON COLUMN tb_mail_send_history.success_yn IS '발송 성공 여부 — Y(성공) | N(실패)';
COMMENT ON COLUMN tb_mail_send_history.failure_reason IS '실패 사유 — 짧은 예외 클래스명 또는 MAIL_DISABLED(메일 설정 없음, D5). 본문·링크는 담지 않음';
COMMENT ON COLUMN tb_mail_send_history.sent_at IS '발송 시도 일시';
COMMENT ON COLUMN tb_mail_send_history.created_at IS '이력 기록 일시';

-- =========================================================
-- 초기 데이터 — 사장님 비밀번호 설정 안내 메일 (S6)
-- =========================================================
INSERT INTO tb_mail_template (template_code, template_name, subject, body_html, body_text) VALUES (
    'OWNER_PASSWORD_SETUP',
    '사장님 비밀번호 설정 안내',
    '[Delivery] {userName}님, 사장님 계정 비밀번호를 설정해 주세요',
    '<div style="font-family: -apple-system, Helvetica, Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px 24px; color: #1a1a1a;">'
        || '<p style="font-size: 16px; line-height: 1.6;">{userName}님, 안녕하세요.</p>'
        || '<p style="font-size: 16px; line-height: 1.6;">Delivery 사장님 계정이 만들어졌어요. 아래 버튼을 눌러 비밀번호를 정해 주세요.</p>'
        || '<p style="text-align: center; margin: 32px 0;">'
        || '<a href="{setupUrl}" style="display: inline-block; background-color: #1F5FE0; color: #ffffff; text-decoration: none; font-size: 16px; font-weight: bold; padding: 14px 32px; border-radius: 8px;">비밀번호 정하기</a>'
        || '</p>'
        || '<p style="font-size: 14px; line-height: 1.6; color: #555555;">이 링크는 {expiresAt}까지 한 번만 쓸 수 있어요.</p>'
        || '<p style="font-size: 14px; line-height: 1.6; color: #888888;">본인이 요청하지 않았다면 이 메일을 무시해 주세요.</p>'
        || '</div>',
    '{userName}님, 안녕하세요.' || chr(10) || chr(10)
        || 'Delivery 사장님 계정이 만들어졌어요. 아래 링크에서 비밀번호를 정해 주세요.' || chr(10) || chr(10)
        || '{setupUrl}' || chr(10) || chr(10)
        || '이 링크는 {expiresAt}까지 한 번만 쓸 수 있어요.' || chr(10)
        || '본인이 요청하지 않았다면 이 메일을 무시해 주세요.'
);
