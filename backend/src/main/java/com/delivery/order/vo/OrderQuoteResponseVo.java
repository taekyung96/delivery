package com.delivery.order.vo;

import com.delivery.store.vo.StoreDetailResponseVo;

import java.util.List;

/**
 * 장바구니 금액. 주문할 수 없는 줄은 금액에 넣지 않는다.
 *
 * @param items          요청한 줄과 같은 순서
 * @param shortageAmount 최소 주문 금액까지 남은 금액. 채웠으면 0
 * @param orderable      이대로 주문할 수 있는지 여부
 */
public record OrderQuoteResponseVo(StoreDetailResponseVo store, List<Item> items, long menuAmount, long deliveryFee,
        long totalAmount, long shortageAmount, boolean orderable) {

    /**
     * @param unavailableReason 주문할 수 없는 이유. 주문할 수 있으면 null
     */
    public record Item(Long menuId, String menuName, String imageUrl, List<OrderItemResponseVo.Option> options,
            int quantity, long lineAmount, String unavailableReason) {
    }
}
