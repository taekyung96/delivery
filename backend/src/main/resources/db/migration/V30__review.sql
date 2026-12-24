-- V30 손님 리뷰 (ADR 0043)
CREATE TABLE tb_review (
    review_id      bigserial   NOT NULL,
    order_id       bigint      NOT NULL,
    store_id       bigint      NOT NULL,
    user_id        bigint      NOT NULL,
    rating         smallint    NOT NULL,
    review_content varchar(500),
    use_yn         char(1)     NOT NULL DEFAULT 'Y',
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT tb_review_pk PRIMARY KEY (review_id),
    CONSTRAINT tb_review_order_id_uk UNIQUE (order_id),
    CONSTRAINT tb_review_order_id_fk FOREIGN KEY (order_id) REFERENCES tb_order (order_id),
    CONSTRAINT tb_review_store_id_fk FOREIGN KEY (store_id) REFERENCES tb_store (store_id),
    CONSTRAINT tb_review_user_id_fk FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT tb_review_rating_ck CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT tb_review_use_yn_ck CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT tb_review_review_content_ck CHECK (use_yn = 'N' OR review_content IS NOT NULL)
);

CREATE INDEX idx_tb_review_store_id ON tb_review (store_id, review_id) WHERE use_yn = 'Y';
CREATE INDEX idx_tb_review_user_id ON tb_review (user_id, review_id) WHERE use_yn = 'Y';

COMMENT ON TABLE tb_review IS '리뷰 — 조리 완료된 주문 1건에 1개. 지운 행도 남겨 같은 주문에 다시 쓰지 못하게 한다';
COMMENT ON COLUMN tb_review.review_id IS '리뷰 ID';
COMMENT ON COLUMN tb_review.order_id IS '주문 ID — 주문당 리뷰 1개';
COMMENT ON COLUMN tb_review.store_id IS '가게 ID — 가게별 조회·평균 별점에 사용';
COMMENT ON COLUMN tb_review.user_id IS '쓴 손님 회원 ID';
COMMENT ON COLUMN tb_review.rating IS '별점 — 1~5';
COMMENT ON COLUMN tb_review.review_content IS '내용 — 10~500자. 지우면 NULL';
COMMENT ON COLUMN tb_review.use_yn IS '사용 여부 — Y(보임) | N(손님이 지움)';
COMMENT ON COLUMN tb_review.created_at IS '작성 일시';
COMMENT ON COLUMN tb_review.updated_at IS '수정 일시';
