package com.delivery.order.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 주문 메뉴의 옵션. 주문 시점의 그룹·선택지 이름과 추가 금액 복사본이다.
 */
@Entity
@Table(name = "tb_order_item_option")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItemOptionEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_item_option_id")
    private Long orderItemOptionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItemEntity orderItem;

    @Column(name = "option_group_name", nullable = false, length = 30)
    private String optionGroupName;

    @Column(name = "option_name", nullable = false, length = 30)
    private String optionName;

    @Column(name = "extra_amount", nullable = false)
    private long extraAmount;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    OrderItemOptionEntity(OrderItemEntity orderItem, SelectedOption selected, int sortOrder) {
        this.orderItem = orderItem;
        this.optionGroupName = selected.optionGroupName();
        this.optionName = selected.optionName();
        this.extraAmount = selected.extraAmount();
        this.sortOrder = sortOrder;
    }

    /** 주문할 때 고른 옵션 1개. */
    public record SelectedOption(String optionGroupName, String optionName, long extraAmount) {
    }
}
