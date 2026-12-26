package com.delivery.payment.service.impl;

import com.delivery.order.entity.CanceledBy;
import com.delivery.order.vo.OrderPaymentVo;
import com.delivery.payment.entity.PaymentEntity;
import com.delivery.payment.entity.PaymentStatus;
import com.delivery.payment.mapper.PaymentMapper;
import com.delivery.payment.service.PaymentService;
import com.delivery.payment.toss.TossClient;
import com.delivery.payment.toss.TossResult;
import com.delivery.payment.vo.PaymentConfirmRequestVo;
import com.delivery.payment.vo.PaymentResultResponseVo;
import com.delivery.payment.vo.RefundRetryResponseVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.function.Consumer;

/**
 * 토스 결제 승인 구현. 토스 호출이 DB 연결을 붙잡지 않도록 이 클래스에는 트랜잭션을 두지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private static final Duration SETTLE_AFTER = Duration.ofMinutes(1);
    private static final Duration ABANDONED_AFTER = Duration.ofMinutes(30);
    private static final int BATCH_SIZE = 50;
    private static final String CANCEL_REASON = "주문을 접수하지 못해 자동으로 취소해요";
    private static final String REJECT_CANCEL_REASON = "가게가 주문을 받지 못해 취소해요";
    private static final String CUSTOMER_CANCEL_REASON = "손님이 주문을 취소했어요";

    private final PaymentRecorder recorder;
    private final PaymentMapper paymentMapper;
    private final TossClient tossClient;
    private final Clock clock;

    @Override
    public PaymentResultResponseVo confirm(Long userId, PaymentConfirmRequestVo request) {
        PaymentRecorder.Attempt attempt = recorder.start(userId, request);
        OrderPaymentVo order = attempt.order();
        PaymentEntity payment = attempt.payment();
        if (payment == null) {
            // 결제 대기가 아닌데 결제가 없다 — 30분이 지나 만료된 주문이다
            return toResponse(order, PaymentStatus.FAILED, null, "결제 시간이 지났어요. 다시 주문해 주세요");
        }
        if (attempt.created()) {
            TossResult result = tossClient.confirm(payment.getPaymentKey(), order.orderNo(),
                    payment.getPaymentAmount());
            payment = applyAndCancel(payment, result);
        } else if (isUnsettled(payment)) {
            payment = settle(payment);
        }
        return toResponse(order, payment.getPaymentStatus(), payment.getPaymentMethod(), failureMessage(payment));
    }

    @Override
    public void refund(Long orderId) {
        recorder.findCancelPending(orderId).ifPresent(this::cancel);
    }

    @Override
    public RefundRetryResponseVo retryRefund(Long orderId) {
        PaymentEntity payment = recorder.startRefundRetry(orderId);
        if (payment.getPaymentStatus() == PaymentStatus.CANCEL_PENDING) {
            payment = cancel(payment);
        }
        return new RefundRetryResponseVo(payment.getPaymentStatus() == PaymentStatus.CANCELED);
    }

    @Override
    public void settleUnfinished() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        // 따로 조회해 한쪽이 많이 밀려도 다른 쪽이 처리되게 한다
        List<Long> unconfirmed = paymentMapper.findUnconfirmedOrderIds(now.minus(SETTLE_AFTER), BATCH_SIZE);
        // 확인하기 전에 표시해, 계속 실패하는 결제가 다음 차례를 막지 않게 한다
        recorder.markConfirmChecked(unconfirmed, now);
        forEach(unconfirmed, orderId -> settle(recorder.find(orderId)));
        forEach(paymentMapper.findDueCancelOrderIds(now, now.minus(SETTLE_AFTER), BATCH_SIZE),
                orderId -> settle(recorder.find(orderId)));
    }

    @Override
    public void expireAbandonedOrders() {
        forEach(paymentMapper.findAbandonedOrderIds(OffsetDateTime.now(clock).minus(ABANDONED_AFTER), BATCH_SIZE),
                recorder::expire);
    }

    /** 토스에 지금 상태를 물어 반영한다. */
    private PaymentEntity settle(PaymentEntity payment) {
        return applyAndCancel(payment, tossClient.find(payment.getPaymentKey()));
    }

    /**
     * 결과를 저장하고, 취소해야 하는 결제면 바로 취소까지 시도한다.
     * 저장에 실패하면 결제는 CONFIRMING으로 남아 예약 작업이 다시 확인한다.
     */
    private PaymentEntity applyAndCancel(PaymentEntity payment, TossResult result) {
        Long orderId = payment.getOrderId();
        try {
            PaymentEntity applied = recorder.apply(orderId, result);
            if (applied.getPaymentStatus() != PaymentStatus.CANCEL_PENDING) {
                return applied;
            }
            return cancel(applied);
        } catch (RuntimeException e) {
            log.error("결제 결과를 저장하지 못했어요. 예약 작업이 다시 확인해요: orderId={}", orderId, e);
            return payment;
        }
    }

    /** 토스에 전액 취소를 요청하고 결과를 저장한다. 실패하면 CANCEL_PENDING으로 남는다. */
    private PaymentEntity cancel(PaymentEntity pending) {
        Long orderId = pending.getOrderId();
        CanceledBy canceledBy = recorder.findCanceledBy(orderId);
        String reason = canceledBy == CanceledBy.OWNER ? REJECT_CANCEL_REASON
                : canceledBy == CanceledBy.CUSTOMER ? CUSTOMER_CANCEL_REASON : CANCEL_REASON;
        return recorder.apply(orderId, tossClient.cancel(pending.getPaymentKey(), reason));
    }

    /** 한 건이 실패해도 나머지를 계속 처리한다. */
    private static void forEach(List<Long> orderIds, Consumer<Long> action) {
        for (Long orderId : orderIds) {
            try {
                action.accept(orderId);
            } catch (RuntimeException e) {
                log.error("결제 뒤처리에 실패했어요: orderId={}", orderId, e);
            }
        }
    }

    private static boolean isUnsettled(PaymentEntity payment) {
        return payment.getPaymentStatus() == PaymentStatus.CONFIRMING
                || payment.getPaymentStatus() == PaymentStatus.CANCEL_PENDING;
    }

    private static PaymentResultResponseVo toResponse(OrderPaymentVo order, PaymentStatus status, String method,
            String failureMessage) {
        return new PaymentResultResponseVo(status, order.orderNo(), order.storeName(), order.itemSummary(),
                order.totalAmount(), method, failureMessage);
    }

    /** 토스 문구를 그대로 보이지 않고, 손님이 할 수 있는 일로 바꾼다. */
    private static String failureMessage(PaymentEntity payment) {
        if (payment.getPaymentStatus() != PaymentStatus.FAILED) {
            return null;
        }
        return switch (payment.getFailureCode()) {
            case "REJECT_CARD_PAYMENT", "EXCEED_MAX_DAILY_PAYMENT_COUNT", "EXCEED_MAX_PAYMENT_AMOUNT",
                 "EXCEED_MAX_AMOUNT", "REJECT_ACCOUNT_PAYMENT" ->
                    "한도나 잔액이 부족해요. 다른 결제 수단으로 결제해 주세요";
            case "INVALID_REJECT_CARD", "INVALID_STOPPED_CARD", "INVALID_CARD_LOST_OR_STOLEN",
                 "INVALID_CARD_EXPIRATION", "REJECT_CARD_COMPANY" ->
                    "카드사에서 결제를 거절했어요. 다른 카드로 결제해 주세요";
            case "EXPIRED" -> "결제 시간이 지났어요. 다시 결제해 주세요";
            default -> "결제를 승인하지 못했어요. 다시 결제해 주세요";
        };
    }

    @Override
    public void deleteByOrderIds(List<Long> orderIds) {
        recorder.deleteByOrderIds(orderIds);
    }
}
