-- V12: 운영자 메일 템플릿 수정·테스트 발송·발송 이력 조회 (ADR 0025)

ALTER TABLE tb_mail_template ADD COLUMN version bigint NOT NULL DEFAULT 0;
COMMENT ON COLUMN tb_mail_template.version IS '낙관적 락 버전 — 운영자가 동시에 고치면 늦은 저장을 거부한다';

ALTER TABLE tb_mail_send_history ADD COLUMN test_yn char(1) NOT NULL DEFAULT 'N';
ALTER TABLE tb_mail_send_history ADD CONSTRAINT tb_mail_send_history_test_yn_ck CHECK (test_yn IN ('Y', 'N'));
COMMENT ON COLUMN tb_mail_send_history.test_yn IS '테스트 발송 여부 — Y(운영자가 자기 주소로 보낸 테스트) | N(실제 발송)';

CREATE INDEX idx_tb_mail_send_history_sent_at ON tb_mail_send_history (sent_at);

-- 에디터 저장 형식(서버가 정화·스타일을 붙인 결과)으로 바꾼다. 문구는 V5와 같다
UPDATE tb_mail_template
   SET body_html = '<div style="font-family: -apple-system, Helvetica, Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px 24px; color: #1a1a1a;">'
        || '<p style="margin: 0 0 12px; font-size: 16px; line-height: 1.6;">{userName}님, 안녕하세요.</p>'
        || '<p style="margin: 0 0 12px; font-size: 16px; line-height: 1.6;">Delivery 사장님 계정이 만들어졌어요. 아래 버튼을 눌러 비밀번호를 정해 주세요.</p>'
        || '<p style="margin: 32px 0; text-align: center;"><a data-mail-button="" href="{setupUrl}" style="display: inline-block; background-color: #1F5FE0; color: #ffffff; text-decoration: none; font-size: 16px; font-weight: bold; padding: 14px 32px; border-radius: 8px;">비밀번호 정하기</a></p>'
        || '<p data-size="small" style="margin: 0 0 8px; font-size: 14px; line-height: 1.6; color: #555555;">이 링크는 {expiresAt}까지 한 번만 쓸 수 있어요.</p>'
        || '<p data-size="small" style="margin: 0 0 8px; font-size: 14px; line-height: 1.6; color: #555555;">본인이 요청하지 않았다면 이 메일을 무시해 주세요.</p>'
        || '</div>',
       updated_at = now()
 WHERE template_code = 'OWNER_PASSWORD_SETUP';
