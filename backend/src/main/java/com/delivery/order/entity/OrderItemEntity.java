package com.delivery.order.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;

/**
 * 주문 메뉴. 주문 시점의 메뉴 이름·가격을 복사해 둔다.
 */
@Entity
@Table(name = "tb_order_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItemEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_item_id")
    private Long orderItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderEntity order;

    @Column(name = "menu_id", nullable = false)
    private Long menuId;

    @Column(name = "menu_name", nullable = false, length = 100)
    private String menuName;

    /** 메뉴 가격에 옵션 추가 금액을 더한 1개 가격. */
    @Column(name = "unit_price", nullable = false)
    private long unitPrice;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    // 주문 상세에서만 읽는다. 메뉴 여러 줄의 옵션을 쿼리 한 번에 가져온다
    @OneToMany(mappedBy = "orderItem", cascade = CascadeType.PERSIST)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 100)
    private List<OrderItemOptionEntity> options = new ArrayList<>();

    OrderItemEntity(OrderEntity order, Long menuId, String menuName, long menuPrice,
            List<OrderItemOptionEntity.SelectedOption> selected, int quantity) {
        this.order = order;
        this.menuId = menuId;
        this.menuName = menuName;
        this.unitPrice = menuPrice
                + selected.stream().mapToLong(OrderItemOptionEntity.SelectedOption::extraAmount).sum();
        this.quantity = quantity;
        selected.forEach(option -> options.add(new OrderItemOptionEntity(this, option, options.size())));
    }

    /** 단가 × 수량 (원). */
    public long getLineAmount() {
        return unitPrice * quantity;
    }
}
