-- V1 초기 스키마: 테이블 13개 + 코드 초기 데이터
-- 기준: docs/project-plan.md §5, .claude/rules/db.md, docs/db/schema.md
-- 운영자 계정은 넣지 않는다. 이메일 암호화 키가 환경 변수에 있어 앱 시작 시 생성한다(로그인 작업).

-- =========================================================
-- 첨부파일 (ADR 0008)
-- =========================================================
CREATE TABLE attach_file_group (
    id         bigserial   NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT attach_file_group_pk PRIMARY KEY (id)
);

COMMENT ON TABLE attach_file_group IS '첨부파일 그룹 — 여러 파일을 하나로 묶는 단위. 사용하는 쪽(store, menu)은 이 ID만 가진다';
COMMENT ON COLUMN attach_file_group.id IS '첨부파일 그룹 ID';
COMMENT ON COLUMN attach_file_group.created_at IS '생성 일시';
COMMENT ON COLUMN attach_file_group.updated_at IS '수정 일시';

CREATE TABLE attach_file (
    id                bigserial    NOT NULL,
    file_group_id     bigint       NOT NULL,
    original_name_enc text         NOT NULL,
    stored_name       varchar(100) NOT NULL,
    file_path         varchar(500) NOT NULL,
    content_type      varchar(100) NOT NULL,
    file_size         bigint       NOT NULL,
    sort_order        integer      NOT NULL DEFAULT 0,
    use_yn            char(1)      NOT NULL DEFAULT 'Y',
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT attach_file_pk PRIMARY KEY (id),
    CONSTRAINT attach_file_stored_name_uk UNIQUE (stored_name),
    CONSTRAINT attach_file_file_group_id_fk FOREIGN KEY (file_group_id) REFERENCES attach_file_group (id),
    CONSTRAINT attach_file_file_size_ck CHECK (file_size >= 0),
    CONSTRAINT attach_file_use_yn_ck CHECK (use_yn IN ('Y', 'N'))
);

CREATE INDEX idx_attach_file_file_group_id ON attach_file (file_group_id);

COMMENT ON TABLE attach_file IS '첨부파일 — 서버 경로에 저장한 파일 1건의 정보';
COMMENT ON COLUMN attach_file.id IS '첨부파일 ID';
COMMENT ON COLUMN attach_file.file_group_id IS '첨부파일 그룹 ID';
COMMENT ON COLUMN attach_file.original_name_enc IS '원본 파일명 — AES-256-GCM 암호화';
COMMENT ON COLUMN attach_file.stored_name IS '저장 파일명 — UUID + 확장자 (예: 3f2a...c1.jpg)';
COMMENT ON COLUMN attach_file.file_path IS '저장 하위 경로 — file.local-path 기준 상대 경로, {용도}/{yyyy}/{MM}/ (예: menu/2026/12/)';
COMMENT ON COLUMN attach_file.content_type IS 'MIME 타입 — 파일 내용으로 판별한 값 (image/jpeg | image/png | image/webp)';
COMMENT ON COLUMN attach_file.file_size IS '파일 크기 (바이트)';
COMMENT ON COLUMN attach_file.sort_order IS '그룹 안 표시 순서 — 작을수록 앞';
COMMENT ON COLUMN attach_file.use_yn IS '사용 여부 — Y(사용) | N(삭제 표시, 실제 파일은 예약 작업이 삭제)';
COMMENT ON COLUMN attach_file.created_at IS '생성 일시';
COMMENT ON COLUMN attach_file.updated_at IS '수정 일시';

-- =========================================================
-- 회원·로그인 (ADR 0006, 0010)
-- =========================================================
CREATE TABLE member (
    id         bigserial    NOT NULL,
    email_enc  text,
    email_hash varchar(64),
    password   varchar(100),
    nickname   varchar(50)  NOT NULL,
    role       varchar(20)  NOT NULL,
    created_at timestamptz  NOT NULL DEFAULT now(),
    updated_at timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT member_pk PRIMARY KEY (id),
    CONSTRAINT member_email_hash_uk UNIQUE (email_hash)
);

COMMENT ON TABLE member IS '회원 — 손님·사장님·운영자';
COMMENT ON COLUMN member.id IS '회원 ID';
COMMENT ON COLUMN member.email_enc IS '이메일 — AES-256-GCM 암호화. 간편 로그인 손님은 없을 수 있음';
COMMENT ON COLUMN member.email_hash IS '이메일 검색용 HMAC-SHA256 — trim + 소문자로 정규화한 뒤 해시. 사장님·운영자 로그인 조회에 사용';
COMMENT ON COLUMN member.password IS '비밀번호 BCrypt 해시 — 사장님·운영자만. 간편 로그인 손님은 NULL';
COMMENT ON COLUMN member.nickname IS '닉네임 — 화면 표시용';
COMMENT ON COLUMN member.role IS '역할 — CUSTOMER(손님) | OWNER(사장님) | ADMIN(운영자). Java enum MemberRole이 단일 출처';
COMMENT ON COLUMN member.created_at IS '가입 일시';
COMMENT ON COLUMN member.updated_at IS '수정 일시';

CREATE TABLE social_account (
    id               bigserial    NOT NULL,
    member_id        bigint       NOT NULL,
    provider         varchar(20)  NOT NULL,
    provider_user_id varchar(100) NOT NULL,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT social_account_pk PRIMARY KEY (id),
    CONSTRAINT social_account_provider_provider_user_id_uk UNIQUE (provider, provider_user_id),
    CONSTRAINT social_account_member_id_fk FOREIGN KEY (member_id) REFERENCES member (id)
);

CREATE INDEX idx_social_account_member_id ON social_account (member_id);

COMMENT ON TABLE social_account IS '간편 로그인 연결 — 회원 1명이 여러 제공자를 연결할 수 있음. 이메일이 아니라 (제공자, 제공자 회원 ID)로 회원을 식별';
COMMENT ON COLUMN social_account.id IS '간편 로그인 연결 ID';
COMMENT ON COLUMN social_account.member_id IS '회원 ID';
COMMENT ON COLUMN social_account.provider IS '제공자 — KAKAO | NAVER | GOOGLE';
COMMENT ON COLUMN social_account.provider_user_id IS '제공자가 발급한 회원 고유 ID';
COMMENT ON COLUMN social_account.created_at IS '연결 일시';
COMMENT ON COLUMN social_account.updated_at IS '수정 일시';

CREATE TABLE refresh_token (
    id         bigserial   NOT NULL,
    member_id  bigint      NOT NULL,
    token_hash varchar(64) NOT NULL,
    expires_at timestamptz NOT NULL,
    is_revoked boolean     NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT refresh_token_pk PRIMARY KEY (id),
    CONSTRAINT refresh_token_token_hash_uk UNIQUE (token_hash),
    CONSTRAINT refresh_token_member_id_fk FOREIGN KEY (member_id) REFERENCES member (id)
);

CREATE INDEX idx_refresh_token_member_id ON refresh_token (member_id);

COMMENT ON TABLE refresh_token IS 'Refresh 토큰 — 원문이 아니라 해시만 저장. 재발급할 때마다 교체(로테이션)';
COMMENT ON COLUMN refresh_token.id IS 'Refresh 토큰 ID';
COMMENT ON COLUMN refresh_token.member_id IS '회원 ID';
COMMENT ON COLUMN refresh_token.token_hash IS '토큰 SHA-256 해시 (16진수 64자)';
COMMENT ON COLUMN refresh_token.expires_at IS '만료 일시 — 발급 후 14일';
COMMENT ON COLUMN refresh_token.is_revoked IS '폐기 여부 — true면 사용 불가 (로그아웃, 교체됨, 재사용 감지)';
COMMENT ON COLUMN refresh_token.created_at IS '발급 일시';
COMMENT ON COLUMN refresh_token.updated_at IS '수정 일시';

-- =========================================================
-- 표시용 코드값 (ADR 0005)
-- =========================================================
CREATE TABLE code_group (
    group_code varchar(30) NOT NULL,
    group_name varchar(50) NOT NULL,
    use_yn     char(1)     NOT NULL DEFAULT 'Y',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT code_group_pk PRIMARY KEY (group_code),
    CONSTRAINT code_group_use_yn_ck CHECK (use_yn IN ('Y', 'N'))
);

COMMENT ON TABLE code_group IS '코드 그룹 — 표시만 하는 코드값의 묶음. 로직이 걸린 상태값은 Java enum으로 관리';
COMMENT ON COLUMN code_group.group_code IS '그룹 코드 — 대문자 snake_case (예: CANCEL_REASON)';
COMMENT ON COLUMN code_group.group_name IS '그룹 이름';
COMMENT ON COLUMN code_group.use_yn IS '사용 여부 — Y(사용) | N(미사용)';
COMMENT ON COLUMN code_group.created_at IS '생성 일시';
COMMENT ON COLUMN code_group.updated_at IS '수정 일시';

CREATE TABLE code (
    group_code varchar(30) NOT NULL,
    code       varchar(30) NOT NULL,
    code_name  varchar(50) NOT NULL,
    sort_order integer     NOT NULL DEFAULT 0,
    use_yn     char(1)     NOT NULL DEFAULT 'Y',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT code_pk PRIMARY KEY (group_code, code),
    CONSTRAINT code_group_code_fk FOREIGN KEY (group_code) REFERENCES code_group (group_code),
    CONSTRAINT code_use_yn_ck CHECK (use_yn IN ('Y', 'N'))
);

COMMENT ON TABLE code IS '코드 — 그룹별 표시용 코드 값. GET /api/codes/{그룹}으로 화면에 제공';
COMMENT ON COLUMN code.group_code IS '그룹 코드';
COMMENT ON COLUMN code.code IS '코드 값 — 대문자 snake_case (예: CHANGE_MIND)';
COMMENT ON COLUMN code.code_name IS '화면 표시 이름';
COMMENT ON COLUMN code.sort_order IS '표시 순서 — 작을수록 앞';
COMMENT ON COLUMN code.use_yn IS '사용 여부 — Y(사용) | N(미사용, 화면 목록에서 제외)';
COMMENT ON COLUMN code.created_at IS '생성 일시';
COMMENT ON COLUMN code.updated_at IS '수정 일시';

-- =========================================================
-- 가게·메뉴
-- =========================================================
CREATE TABLE store (
    id                  bigserial    NOT NULL,
    owner_id            bigint       NOT NULL,
    name                varchar(100) NOT NULL,
    category_code       varchar(30)  NOT NULL,
    min_order_amount    bigint       NOT NULL DEFAULT 0,
    delivery_fee        bigint       NOT NULL DEFAULT 0,
    is_open             boolean      NOT NULL DEFAULT false,
    image_file_group_id bigint,
    use_yn              char(1)      NOT NULL DEFAULT 'Y',
    created_at          timestamptz  NOT NULL DEFAULT now(),
    updated_at          timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT store_pk PRIMARY KEY (id),
    CONSTRAINT store_owner_id_fk FOREIGN KEY (owner_id) REFERENCES member (id),
    CONSTRAINT store_image_file_group_id_fk FOREIGN KEY (image_file_group_id) REFERENCES attach_file_group (id),
    CONSTRAINT store_min_order_amount_ck CHECK (min_order_amount >= 0),
    CONSTRAINT store_delivery_fee_ck CHECK (delivery_fee >= 0),
    CONSTRAINT store_use_yn_ck CHECK (use_yn IN ('Y', 'N'))
);

CREATE INDEX idx_store_owner_id ON store (owner_id);

COMMENT ON TABLE store IS '가게';
COMMENT ON COLUMN store.id IS '가게 ID';
COMMENT ON COLUMN store.owner_id IS '사장님 회원 ID';
COMMENT ON COLUMN store.name IS '가게 이름';
COMMENT ON COLUMN store.category_code IS '가게 분류 — 코드 그룹 STORE_CATEGORY의 코드 값';
COMMENT ON COLUMN store.min_order_amount IS '최소 주문 금액 (원) — 메뉴 금액 합계(배달팁 제외) 기준';
COMMENT ON COLUMN store.delivery_fee IS '배달팁 (원) — 주문할 때 customer_order.delivery_fee로 복사';
COMMENT ON COLUMN store.is_open IS '영업 중 여부 — true일 때만 주문 가능';
COMMENT ON COLUMN store.image_file_group_id IS '대표 사진 첨부파일 그룹 ID — 없으면 NULL';
COMMENT ON COLUMN store.use_yn IS '사용 여부 — Y(사용) | N(삭제 표시, 목록·주문에서 제외). 주문 이력이 참조하므로 행은 지우지 않는다';
COMMENT ON COLUMN store.created_at IS '등록 일시';
COMMENT ON COLUMN store.updated_at IS '수정 일시';

CREATE TABLE menu (
    id                  bigserial    NOT NULL,
    store_id            bigint       NOT NULL,
    name                varchar(100) NOT NULL,
    price               bigint       NOT NULL,
    is_sold_out         boolean      NOT NULL DEFAULT false,
    image_file_group_id bigint,
    use_yn              char(1)      NOT NULL DEFAULT 'Y',
    created_at          timestamptz  NOT NULL DEFAULT now(),
    updated_at          timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT menu_pk PRIMARY KEY (id),
    CONSTRAINT menu_store_id_fk FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT menu_image_file_group_id_fk FOREIGN KEY (image_file_group_id) REFERENCES attach_file_group (id),
    CONSTRAINT menu_price_ck CHECK (price >= 0),
    CONSTRAINT menu_use_yn_ck CHECK (use_yn IN ('Y', 'N'))
);

CREATE INDEX idx_menu_store_id ON menu (store_id);

COMMENT ON TABLE menu IS '메뉴';
COMMENT ON COLUMN menu.id IS '메뉴 ID';
COMMENT ON COLUMN menu.store_id IS '가게 ID';
COMMENT ON COLUMN menu.name IS '메뉴 이름 — 주문할 때 order_item.menu_name으로 복사';
COMMENT ON COLUMN menu.price IS '가격 (원) — 주문할 때 order_item.unit_price로 복사';
COMMENT ON COLUMN menu.is_sold_out IS '품절 여부 — true면 주문 불가';
COMMENT ON COLUMN menu.image_file_group_id IS '메뉴 사진 첨부파일 그룹 ID — 없으면 NULL';
COMMENT ON COLUMN menu.use_yn IS '사용 여부 — Y(사용) | N(삭제 표시, 목록·주문에서 제외). 주문 이력(order_item)이 참조하므로 행은 지우지 않는다';
COMMENT ON COLUMN menu.created_at IS '등록 일시';
COMMENT ON COLUMN menu.updated_at IS '수정 일시';

-- =========================================================
-- 주문·결제 (ADR 0003)
-- =========================================================
CREATE TABLE customer_order (
    id                          bigserial    NOT NULL,
    order_no                    varchar(30)  NOT NULL,
    member_id                   bigint       NOT NULL,
    store_id                    bigint       NOT NULL,
    menu_amount                 bigint       NOT NULL,
    delivery_fee                bigint       NOT NULL,
    total_amount                bigint       NOT NULL,
    status                      varchar(30)  NOT NULL DEFAULT 'PAYMENT_PENDING',
    cancel_reason_code          varchar(30),
    cancel_reason_detail        varchar(200),
    canceled_by                 varchar(20),
    canceled_at                 timestamptz,
    receiver_phone_enc          text         NOT NULL,
    delivery_address_enc        text         NOT NULL,
    delivery_address_detail_enc text,
    request_memo                varchar(200),
    version                     bigint       NOT NULL DEFAULT 0,
    created_at                  timestamptz  NOT NULL DEFAULT now(),
    updated_at                  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT customer_order_pk PRIMARY KEY (id),
    CONSTRAINT customer_order_order_no_uk UNIQUE (order_no),
    CONSTRAINT customer_order_member_id_fk FOREIGN KEY (member_id) REFERENCES member (id),
    CONSTRAINT customer_order_store_id_fk FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT customer_order_menu_amount_ck CHECK (menu_amount >= 0),
    CONSTRAINT customer_order_delivery_fee_ck CHECK (delivery_fee >= 0),
    CONSTRAINT customer_order_total_amount_ck CHECK (total_amount = menu_amount + delivery_fee)
);

CREATE INDEX idx_customer_order_member_id ON customer_order (member_id);
CREATE INDEX idx_customer_order_store_id ON customer_order (store_id);

COMMENT ON TABLE customer_order IS '주문 — 주문 시점의 금액·배송지를 복사해 둔다. order가 SQL 예약어라 customer_order로 이름 지음';
COMMENT ON COLUMN customer_order.id IS '주문 ID';
COMMENT ON COLUMN customer_order.order_no IS '주문 번호 — 화면 표시·토스 orderId로 사용';
COMMENT ON COLUMN customer_order.member_id IS '주문한 손님 회원 ID';
COMMENT ON COLUMN customer_order.store_id IS '가게 ID';
COMMENT ON COLUMN customer_order.menu_amount IS '메뉴 금액 합계 (원) — order_item의 unit_price × quantity 합. 최소 주문 금액 검사 기준';
COMMENT ON COLUMN customer_order.delivery_fee IS '배달팁 (원) — 주문 시점의 store.delivery_fee 복사본';
COMMENT ON COLUMN customer_order.total_amount IS '결제 총액 (원) — menu_amount + delivery_fee. 서버에서만 계산하고, 결제 승인 때 요청 금액과 비교';
COMMENT ON COLUMN customer_order.status IS '주문 상태 — PAYMENT_PENDING(결제 대기) | PAID(결제 완료) | ACCEPTED(수락) | COOKING(조리 중) | COMPLETED(조리 완료) | FAILED(결제 실패) | CANCELED(취소). Java enum OrderStatus가 단일 출처';
COMMENT ON COLUMN customer_order.cancel_reason_code IS '취소·거절 사유 — 코드 그룹 CANCEL_REASON(손님 취소) 또는 REJECT_REASON(가게 거절)의 코드 값. 취소되지 않았으면 NULL';
COMMENT ON COLUMN customer_order.cancel_reason_detail IS '직접 입력한 취소·거절 사유 — 사유 코드가 ETC(기타)일 때 저장';
COMMENT ON COLUMN customer_order.canceled_by IS '취소 주체 — CUSTOMER(손님 취소, 사유 그룹 CANCEL_REASON) | OWNER(가게 거절, 사유 그룹 REJECT_REASON) | SYSTEM(결제 대기 만료 등). 취소되지 않았으면 NULL. Java enum이 단일 출처';
COMMENT ON COLUMN customer_order.canceled_at IS '취소 일시 — 취소되지 않았으면 NULL';
COMMENT ON COLUMN customer_order.receiver_phone_enc IS '받는 사람 연락처 — AES-256-GCM 암호화';
COMMENT ON COLUMN customer_order.delivery_address_enc IS '배송지 주소 — AES-256-GCM 암호화';
COMMENT ON COLUMN customer_order.delivery_address_detail_enc IS '배송지 상세 주소 — AES-256-GCM 암호화. 없으면 NULL';
COMMENT ON COLUMN customer_order.request_memo IS '가게 요청 사항';
COMMENT ON COLUMN customer_order.version IS '낙관적 락 버전 — JPA @Version. 동시 상태 변경(취소와 수락 등) 충돌 감지';
COMMENT ON COLUMN customer_order.created_at IS '주문 일시';
COMMENT ON COLUMN customer_order.updated_at IS '수정 일시';

CREATE TABLE order_item (
    id         bigserial    NOT NULL,
    order_id   bigint       NOT NULL,
    menu_id    bigint       NOT NULL,
    menu_name  varchar(100) NOT NULL,
    unit_price bigint       NOT NULL,
    quantity   integer      NOT NULL,
    created_at timestamptz  NOT NULL DEFAULT now(),
    updated_at timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT order_item_pk PRIMARY KEY (id),
    CONSTRAINT order_item_order_id_fk FOREIGN KEY (order_id) REFERENCES customer_order (id),
    CONSTRAINT order_item_menu_id_fk FOREIGN KEY (menu_id) REFERENCES menu (id),
    CONSTRAINT order_item_unit_price_ck CHECK (unit_price >= 0),
    CONSTRAINT order_item_quantity_ck CHECK (quantity >= 1)
);

CREATE INDEX idx_order_item_order_id ON order_item (order_id);

COMMENT ON TABLE order_item IS '주문 메뉴 — 주문 시점의 메뉴 이름·가격을 복사해 둔다. 메뉴가 바뀌어도 과거 주문은 그대로';
COMMENT ON COLUMN order_item.id IS '주문 메뉴 ID';
COMMENT ON COLUMN order_item.order_id IS '주문 ID';
COMMENT ON COLUMN order_item.menu_id IS '메뉴 ID — 원본 메뉴 참조용';
COMMENT ON COLUMN order_item.menu_name IS '주문 시점 메뉴 이름';
COMMENT ON COLUMN order_item.unit_price IS '주문 시점 메뉴 가격 (원)';
COMMENT ON COLUMN order_item.quantity IS '수량 — 1 이상';
COMMENT ON COLUMN order_item.created_at IS '생성 일시';
COMMENT ON COLUMN order_item.updated_at IS '수정 일시';

CREATE TABLE payment (
    id          bigserial    NOT NULL,
    order_id    bigint       NOT NULL,
    payment_key varchar(200) NOT NULL,
    amount      bigint       NOT NULL,
    status      varchar(30)  NOT NULL,
    approved_at timestamptz,
    version     bigint       NOT NULL DEFAULT 0,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT payment_pk PRIMARY KEY (id),
    CONSTRAINT payment_order_id_uk UNIQUE (order_id),
    CONSTRAINT payment_payment_key_uk UNIQUE (payment_key),
    CONSTRAINT payment_order_id_fk FOREIGN KEY (order_id) REFERENCES customer_order (id),
    CONSTRAINT payment_amount_ck CHECK (amount >= 0)
);

COMMENT ON TABLE payment IS '결제 — 토스페이먼츠 승인 결과. 주문 1건에 1건 (취소·환불 컬럼은 결제 연동 작업 때 추가)';
COMMENT ON COLUMN payment.id IS '결제 ID';
COMMENT ON COLUMN payment.order_id IS '주문 ID — 주문당 1건(중복 결제 방지)';
COMMENT ON COLUMN payment.payment_key IS '토스 결제 키 — 승인·취소·조회 요청에 사용. 로그에 전체 값을 남기지 않는다';
COMMENT ON COLUMN payment.amount IS '결제 금액 (원)';
COMMENT ON COLUMN payment.status IS '결제 상태 — Java enum PaymentStatus가 단일 출처 (값 목록은 결제 연동 작업 때 확정)';
COMMENT ON COLUMN payment.approved_at IS '토스 승인 일시';
COMMENT ON COLUMN payment.version IS '낙관적 락 버전 — JPA @Version. 승인·취소·웹훅 동시 처리 충돌 감지';
COMMENT ON COLUMN payment.created_at IS '생성 일시';
COMMENT ON COLUMN payment.updated_at IS '수정 일시';

-- =========================================================
-- 예약 작업 잠금 (ADR 0007, ShedLock)
-- 컬럼 이름·타입은 ShedLock README의 PostgreSQL 스키마를 따른다. 라이브러리 테이블이라 created_at/updated_at을 두지 않는다.
-- =========================================================
CREATE TABLE shedlock (
    name       varchar(64)  NOT NULL,
    lock_until timestamp    NOT NULL,
    locked_at  timestamp    NOT NULL,
    locked_by  varchar(255) NOT NULL,
    CONSTRAINT shedlock_pk PRIMARY KEY (name)
);

COMMENT ON TABLE shedlock IS '예약 작업 잠금 — WAS 여러 대 중 한 곳에서만 @Scheduled 작업이 실행되게 한다 (ShedLock 라이브러리 관리)';
COMMENT ON COLUMN shedlock.name IS '작업 이름 — @SchedulerLock(name)';
COMMENT ON COLUMN shedlock.lock_until IS '잠금 유지 시각 — 이 시각 전에는 다른 WAS가 실행하지 않음';
COMMENT ON COLUMN shedlock.locked_at IS '잠금 획득 시각';
COMMENT ON COLUMN shedlock.locked_by IS '잠금을 잡은 WAS 식별값 (호스트 이름)';

-- =========================================================
-- 코드 초기 데이터 (기획서 §5)
-- =========================================================
INSERT INTO code_group (group_code, group_name) VALUES
    ('CANCEL_REASON', '손님 취소 사유'),
    ('REJECT_REASON', '가게 거절 사유'),
    ('STORE_CATEGORY', '가게 분류');

INSERT INTO code (group_code, code, code_name, sort_order) VALUES
    ('CANCEL_REASON', 'CHANGE_MIND', '단순 변심', 1),
    ('CANCEL_REASON', 'WRONG_ORDER', '주문 내용 실수', 2),
    ('CANCEL_REASON', 'WAIT_TOO_LONG', '수락 대기가 길어서', 3),
    ('CANCEL_REASON', 'CHANGE_PAYMENT', '결제 수단 변경', 4),
    ('CANCEL_REASON', 'ETC', '기타', 5),
    ('REJECT_REASON', 'OUT_OF_STOCK', '재료 소진', 1),
    ('REJECT_REASON', 'TOO_BUSY', '주문 폭주', 2),
    ('REJECT_REASON', 'CLOSING', '영업 마감', 3),
    ('REJECT_REASON', 'OUT_OF_AREA', '배달 불가 지역', 4),
    ('REJECT_REASON', 'ETC', '기타', 5),
    ('STORE_CATEGORY', 'KOREAN', '한식', 1),
    ('STORE_CATEGORY', 'CHICKEN', '치킨', 2),
    ('STORE_CATEGORY', 'PIZZA', '피자', 3),
    ('STORE_CATEGORY', 'CHINESE', '중식', 4),
    ('STORE_CATEGORY', 'JAPANESE', '일식·돈가스', 5),
    ('STORE_CATEGORY', 'SNACK', '분식', 6),
    ('STORE_CATEGORY', 'FAST_FOOD', '패스트푸드', 7),
    ('STORE_CATEGORY', 'CAFE', '카페·디저트', 8);
