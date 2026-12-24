-- 운영자 권한과 메뉴 (ADR 0037)

CREATE TABLE tb_admin_menu_group (
    menu_group_code varchar(30) NOT NULL,
    menu_group_name varchar(20) NOT NULL,
    display_order   integer     NOT NULL,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_admin_menu_group_pk PRIMARY KEY (menu_group_code)
);

COMMENT ON TABLE tb_admin_menu_group IS '운영자 왼쪽 메뉴의 묶음';
COMMENT ON COLUMN tb_admin_menu_group.menu_group_code IS '묶음 코드 (자연키)';
COMMENT ON COLUMN tb_admin_menu_group.menu_group_name IS '화면에 보이는 묶음 이름';
COMMENT ON COLUMN tb_admin_menu_group.display_order IS '묶음 표시 순서';
COMMENT ON COLUMN tb_admin_menu_group.created_at IS '생성 일시';
COMMENT ON COLUMN tb_admin_menu_group.updated_at IS '수정 일시';

CREATE TABLE tb_admin_menu (
    menu_code       varchar(30)  NOT NULL,
    menu_group_code varchar(30)  NOT NULL,
    menu_name       varchar(20)  NOT NULL,
    menu_description varchar(100) NOT NULL,
    display_order   integer      NOT NULL,
    use_yn          char(1)      NOT NULL DEFAULT 'Y',
    master_only_yn  char(1)      NOT NULL DEFAULT 'N',
    created_at      timestamptz  NOT NULL DEFAULT now(),
    updated_at      timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT tb_admin_menu_pk PRIMARY KEY (menu_code),
    CONSTRAINT tb_admin_menu_menu_group_code_fk FOREIGN KEY (menu_group_code)
        REFERENCES tb_admin_menu_group (menu_group_code),
    CONSTRAINT tb_admin_menu_use_yn_ck CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT tb_admin_menu_master_only_yn_ck CHECK (master_only_yn IN ('Y', 'N')),
    -- 운영자·권한과 시스템 설정은 숨길 수 없다
    CONSTRAINT tb_admin_menu_menu_code_ck CHECK (menu_code NOT IN ('STAFF', 'SETTING') OR use_yn = 'Y')
);

COMMENT ON TABLE tb_admin_menu IS '운영자 메뉴 — 추가는 화면을 개발할 때 마이그레이션으로 한다';
COMMENT ON COLUMN tb_admin_menu.menu_code IS '메뉴 코드 (자연키) — 코드의 AdminMenu 이름';
COMMENT ON COLUMN tb_admin_menu.menu_group_code IS '묶음 코드';
COMMENT ON COLUMN tb_admin_menu.menu_name IS '화면에 보이는 메뉴 이름';
COMMENT ON COLUMN tb_admin_menu.menu_description IS '권한 편집 화면에 보이는 설명';
COMMENT ON COLUMN tb_admin_menu.display_order IS '묶음 안의 표시 순서';
COMMENT ON COLUMN tb_admin_menu.use_yn IS '사용 여부 — Y(사용) | N(숨김, 마스터도 못 씀)';
COMMENT ON COLUMN tb_admin_menu.master_only_yn IS '마스터 전용 여부 — Y(다른 권한에 줄 수 없음) | N';
COMMENT ON COLUMN tb_admin_menu.created_at IS '생성 일시';
COMMENT ON COLUMN tb_admin_menu.updated_at IS '수정 일시';

CREATE TABLE tb_admin_role (
    admin_role_id bigserial   NOT NULL,
    role_name     varchar(20) NOT NULL,
    role_level    integer     NOT NULL,
    master_yn     char(1)     NOT NULL DEFAULT 'N',
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_admin_role_pk PRIMARY KEY (admin_role_id),
    CONSTRAINT tb_admin_role_role_name_uk UNIQUE (role_name),
    CONSTRAINT tb_admin_role_role_level_ck CHECK (role_level BETWEEN 1 AND 5),
    CONSTRAINT tb_admin_role_master_yn_ck CHECK (master_yn IN ('Y', 'N') AND (role_level = 1) = (master_yn = 'Y'))
);
-- 마스터 권한은 하나 — 권한·운영자를 바꾸는 작업이 이 행을 잠가 순서대로 처리한다
CREATE UNIQUE INDEX idx_tb_admin_role_master ON tb_admin_role (master_yn) WHERE master_yn = 'Y';

COMMENT ON TABLE tb_admin_role IS '운영자 권한';
COMMENT ON COLUMN tb_admin_role.admin_role_id IS '권한 ID';
COMMENT ON COLUMN tb_admin_role.role_name IS '권한 이름';
COMMENT ON COLUMN tb_admin_role.role_level IS '레벨 1~5 — 숫자가 작을수록 높다. 1은 마스터만';
COMMENT ON COLUMN tb_admin_role.master_yn IS '마스터 여부 — Y(모든 메뉴, 고치거나 지울 수 없음) | N';
COMMENT ON COLUMN tb_admin_role.created_at IS '생성 일시';
COMMENT ON COLUMN tb_admin_role.updated_at IS '수정 일시';

CREATE TABLE tb_admin_role_menu (
    admin_role_id bigint      NOT NULL,
    menu_code     varchar(30) NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_admin_role_menu_pk PRIMARY KEY (admin_role_id, menu_code),
    CONSTRAINT tb_admin_role_menu_admin_role_id_fk FOREIGN KEY (admin_role_id)
        REFERENCES tb_admin_role (admin_role_id),
    CONSTRAINT tb_admin_role_menu_menu_code_fk FOREIGN KEY (menu_code) REFERENCES tb_admin_menu (menu_code)
);

COMMENT ON TABLE tb_admin_role_menu IS '권한이 쓸 수 있는 메뉴 — 마스터는 행 없이 모든 메뉴를 쓴다';
COMMENT ON COLUMN tb_admin_role_menu.admin_role_id IS '권한 ID';
COMMENT ON COLUMN tb_admin_role_menu.menu_code IS '메뉴 코드';
COMMENT ON COLUMN tb_admin_role_menu.created_at IS '생성 일시';
COMMENT ON COLUMN tb_admin_role_menu.updated_at IS '수정 일시';

INSERT INTO tb_admin_menu_group (menu_group_code, menu_group_name, display_order) VALUES
    ('MEMBER', '회원·가게', 1),
    ('OPERATION', '운영', 2),
    ('RECORD', '기록·설정', 3);

INSERT INTO tb_admin_menu (menu_code, menu_group_code, menu_name, menu_description, display_order, master_only_yn) VALUES
    ('OWNER', 'MEMBER', '사장님 관리', '사장님 등록·정지, 설정 링크 다시 보내기', 1, 'N'),
    ('STORE', 'MEMBER', '가게 조회', '가게와 메뉴 보기', 2, 'N'),
    ('ORDER', 'OPERATION', '주문 조회', '주문과 결제 내용 보기', 1, 'N'),
    ('MAIL', 'OPERATION', '메일 관리', '템플릿 수정, 캠페인 보내기', 2, 'N'),
    ('NOTICE', 'OPERATION', '공지·이벤트', '공지 쓰기·수정·삭제', 3, 'N'),
    ('LOGIN_HISTORY', 'RECORD', '로그인 이력', '로그인 시도 보기', 1, 'N'),
    ('AUDIT', 'RECORD', '작업 기록', '운영자가 한 일 보기', 2, 'N'),
    ('CODE', 'RECORD', '공통 코드', '가게 분류, 거절·취소 사유 바꾸기', 3, 'N'),
    ('STAFF', 'RECORD', '운영자·권한', '내 권한과 아래 레벨의 운영자·권한만', 4, 'N'),
    ('SETTING', 'RECORD', '시스템 설정', '마스터만', 5, 'Y');

INSERT INTO tb_admin_role (role_name, role_level, master_yn) VALUES
    ('마스터', 1, 'Y'),
    ('운영 관리자', 2, 'N'),
    ('일반 운영자', 3, 'N');

INSERT INTO tb_admin_role_menu (admin_role_id, menu_code)
SELECT r.admin_role_id, m.menu_code
FROM tb_admin_role r
JOIN tb_admin_menu m ON m.master_only_yn = 'N'
WHERE r.role_name = '운영 관리자'
   OR (r.role_name = '일반 운영자' AND m.menu_code IN ('OWNER', 'STORE', 'ORDER', 'MAIL', 'NOTICE', 'CODE'));

ALTER TABLE tb_user ADD COLUMN admin_role_id bigint;
COMMENT ON COLUMN tb_user.admin_role_id IS '운영자 권한 ID — 운영자(ADMIN)만 값이 있다';

-- 지금 있는 운영자는 모두 마스터
UPDATE tb_user
   SET admin_role_id = (SELECT admin_role_id FROM tb_admin_role WHERE master_yn = 'Y')
 WHERE user_role = 'ADMIN';

ALTER TABLE tb_user
    ADD CONSTRAINT tb_user_admin_role_id_fk FOREIGN KEY (admin_role_id) REFERENCES tb_admin_role (admin_role_id),
    ADD CONSTRAINT tb_user_admin_role_id_ck CHECK ((user_role = 'ADMIN') = (admin_role_id IS NOT NULL));
CREATE INDEX idx_tb_user_admin_role_id ON tb_user (admin_role_id);

-- 작업 대상이 운영자인 기록을 볼 수 있는 범위로 거르기 위한 값
ALTER TABLE tb_admin_audit_log
    ADD COLUMN target_user_id bigint,
    ADD CONSTRAINT tb_admin_audit_log_target_user_id_fk FOREIGN KEY (target_user_id) REFERENCES tb_user (user_id);
COMMENT ON COLUMN tb_admin_audit_log.target_user_id IS '작업 대상이 운영자일 때 그 회원 ID — 그 밖에는 NULL';

INSERT INTO tb_mail_template (template_code, template_name, subject, body_html, body_text)
SELECT 'ADMIN_PASSWORD_SETUP',
       '운영자 비밀번호 설정 안내',
       '[Delivery] {userName}님, 운영자 계정 비밀번호를 설정해 주세요',
       '<div style="font-family: -apple-system, Helvetica, Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 32px 24px; color: #1a1a1a;">'
        || '<p style="margin: 0 0 12px; font-size: 16px; line-height: 1.6;">{userName}님, 안녕하세요.</p>'
        || '<p style="margin: 0 0 12px; font-size: 16px; line-height: 1.6;">Delivery 운영자 계정이 만들어졌어요. 아래 버튼을 눌러 비밀번호를 정해 주세요.</p>'
        || '<p style="margin: 32px 0; text-align: center;"><a data-mail-button="" href="{setupUrl}" style="display: inline-block; background-color: #1F5FE0; color: #ffffff; text-decoration: none; font-size: 16px; font-weight: bold; padding: 14px 32px; border-radius: 8px;">비밀번호 정하기</a></p>'
        || '<p data-size="small" style="margin: 0 0 8px; font-size: 14px; line-height: 1.6; color: #555555;">이 링크는 {expiresAt}까지 한 번만 쓸 수 있어요.</p>'
        || '<p data-size="small" style="margin: 0 0 8px; font-size: 14px; line-height: 1.6; color: #555555;">본인이 요청하지 않았다면 이 메일을 무시해 주세요.</p>'
        || '</div>',
       '{userName}님, 안녕하세요.' || chr(10) || chr(10)
        || 'Delivery 운영자 계정이 만들어졌어요. 아래 링크에서 비밀번호를 정해 주세요.' || chr(10) || chr(10)
        || '{setupUrl}' || chr(10) || chr(10)
        || '이 링크는 {expiresAt}까지 한 번만 쓸 수 있어요.' || chr(10)
        || '본인이 요청하지 않았다면 이 메일을 무시해 주세요.';
