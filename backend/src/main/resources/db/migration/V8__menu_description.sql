ALTER TABLE tb_menu ADD COLUMN menu_description varchar(100);
COMMENT ON COLUMN tb_menu.menu_description IS '메뉴 설명 (선택, 100자 이하) — 손님 가게 상세에서 이름 아래 한 줄로 보인다';
