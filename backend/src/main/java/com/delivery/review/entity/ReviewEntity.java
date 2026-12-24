package com.delivery.review.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

/**
 * 손님 리뷰. 주문 1건에 1개다.
 */
@Entity
@Table(name = "tb_review")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_id")
    private Long reviewId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "rating", nullable = false)
    private short rating;

    @Column(name = "review_content", length = 500)
    private String content;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false)
    private boolean use = true;

    public static ReviewEntity create(Long orderId, Long storeId, Long userId, int rating, String content) {
        ReviewEntity review = new ReviewEntity();
        review.orderId = orderId;
        review.storeId = storeId;
        review.userId = userId;
        review.change(rating, content);
        return review;
    }

    public void change(int rating, String content) {
        this.rating = (short) rating;
        this.content = content;
    }

    /** 지운다. 같은 주문에 다시 쓰지 못하게 행은 남기고 내용만 비운다. */
    public void delete() {
        this.use = false;
        this.content = null;
    }
}
