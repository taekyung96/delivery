package com.delivery.order.vo;

/**
 * 결제를 시작할 주문. orderName은 결제창에 보이는 이름이다.
 */
public record OrderCreateResponseVo(String orderNo, String orderName, long totalAmount) {
}
