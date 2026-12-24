package com.delivery.payment.service;

import com.delivery.payment.vo.PaymentConfirmRequestVo;
import com.delivery.payment.vo.PaymentResultResponseVo;
import com.delivery.payment.vo.RefundRetryResponseVo;
import java.util.List;

/**
 * 토스 결제 승인과 뒤처리 (ADR 0039).
 */
public interface PaymentService {

    /**
     * 결제를 승인한다. 이미 승인을 요청한 주문이면 새로 승인하지 않고 지금 결과를 확인해 돌려준다.
     * 결과를 모르면 CONFIRMING을 돌려주고 예약 작업이 이어서 확인한다.
     */
    PaymentResultResponseVo confirm(Long userId, PaymentConfirmRequestVo request);

    /** 취소해야 하는 결제면 토스에 전액 취소를 요청한다. 그 밖의 결제나 결제가 없는 주문은 아무것도 하지 않는다. */
    void refund(Long orderId);

    /** 운영자가 환불을 바로 다시 요청한다. 이미 환불된 주문이면 토스를 부르지 않는다. */
    RefundRetryResponseVo retryRefund(Long orderId);

    /** 결과를 모르는 결제를 다시 확인하고, 취소할 때가 된 결제를 취소한다. */
    void settleUnfinished();

    /** 결제하지 않고 30분이 지난 주문을 결제 실패로 바꾼다. */
    void expireAbandonedOrders();

    /** 보관 기간이 지난 주문의 결제를 지운다. */
    void deleteByOrderIds(List<Long> orderIds);
}
