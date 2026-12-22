-- 대표 메뉴 표시 (ADR 0028)

ALTER TABLE tb_menu ADD COLUMN signature_yn char(1) NOT NULL DEFAULT 'N';
ALTER TABLE tb_menu ADD CONSTRAINT tb_menu_signature_yn_ck CHECK (signature_yn IN ('Y', 'N'));

COMMENT ON COLUMN tb_menu.signature_yn IS '대표 메뉴 여부 — Y(대표) | N(일반). 가게당 Y는 최대 10개(삭제된 메뉴 제외)';
