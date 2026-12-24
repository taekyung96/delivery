package com.delivery.order.service;

import com.delivery.order.vo.OrderPaymentVo;

/**
 * 결제 도메인이 주문을 확인하고 상태를 바꾸는 창구. 결제 트랜잭션 안에서만 부른다.
 */
public interface OrderPaymentService {

    /** 내 주문을 잠그고 가져온다. 없거나 남의 주문이면 ORDER_NOT_FOUND. */
    OrderPaymentVo lockMyOrder(Long userId, String orderNo);

    OrderPaymentVo lockOrder(Long orderId);

    /** 결제 완료로 바꾸고 사장님에게 새 주문을 알린다. 결제 대기에서만 가능하다. */
    void markPaid(Long orderId);

    /** 결제 실패로 바꾼다. 결제 대기에서만 가능하다. */
    void markFailed(Long orderId);
}
