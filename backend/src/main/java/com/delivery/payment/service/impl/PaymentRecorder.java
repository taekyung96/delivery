package com.delivery.payment.service.impl;

import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.order.entity.CanceledBy;
import com.delivery.order.service.OrderPaymentService;
import com.delivery.order.vo.OrderPaymentVo;
import com.delivery.payment.entity.PaymentEntity;
import com.delivery.payment.entity.PaymentStatus;
import com.delivery.payment.repository.PaymentRepository;
import com.delivery.payment.toss.TossResult;
import com.delivery.payment.vo.PaymentConfirmRequestVo;
import com.delivery.payment.vo.TossPaymentResponseVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 결제의 DB 작업. 토스 호출 앞뒤로 짧은 트랜잭션을 나눠 쓰려고 {@link PaymentServiceImpl}과 분리했다.
 * 모든 작업은 주문 행을 먼저 잠가 같은 주문의 승인·재확인·만료가 겹치지 않게 한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class PaymentRecorder {

    /** 이 시간이 지나 승인이 확인되면 손님이 이미 떠났다고 보고 취소한다. */
    static final Duration APPROVAL_LIMIT = Duration.ofMinutes(10);

    private final PaymentRepository paymentRepository;
    private final OrderPaymentService orderPaymentService;
    private final AdminAuditService adminAuditService;
    private final Clock clock;

    /**
     * @param payment 결제. 승인을 요청한 적 없이 끝난 주문이면 null
     * @param created 이번 호출에서 새로 만들었는지 여부 — true일 때만 승인을 요청한다
     */
    record Attempt(OrderPaymentVo order, PaymentEntity payment, boolean created) {
    }

    /** 트랜잭션 ①: 주문과 금액을 확인하고 승인 확인 중인 결제를 넣는다. */
    @Transactional
    Attempt start(Long userId, PaymentConfirmRequestVo request) {
        OrderPaymentVo order = orderPaymentService.lockMyOrder(userId, request.orderNo());
        PaymentEntity existing = paymentRepository.findByOrderId(order.orderId()).orElse(null);
        if (existing != null || !order.isPending()) {
            return new Attempt(order, existing, false);
        }
        if (order.totalAmount() != request.amount()) {
            throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_MISMATCH);
        }
        if (paymentRepository.existsByPaymentKey(request.paymentKey())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "다른 주문에 쓴 결제예요");
        }
        PaymentEntity payment = paymentRepository.saveAndFlush(
                PaymentEntity.confirming(order.orderId(), request.paymentKey(), order.totalAmount()));
        return new Attempt(order, payment, true);
    }

    @Transactional(readOnly = true)
    PaymentEntity find(Long orderId) {
        return paymentRepository.findByOrderId(orderId).orElseThrow();
    }

    /** 승인 결과를 다시 확인할 결제를 확인 순서의 맨 뒤로 보낸다. */
    @Transactional
    void markConfirmChecked(List<Long> orderIds, OffsetDateTime now) {
        paymentRepository.markConfirmChecked(orderIds, now);
    }

    /** 트랜잭션 ②: 토스 결과를 결제와 주문에 반영한다. 이미 끝난 결제는 바꾸지 않는다. */
    @Transactional
    PaymentEntity apply(Long orderId, TossResult result) {
        OrderPaymentVo order = orderPaymentService.lockOrder(orderId);
        PaymentEntity payment = paymentRepository.findByOrderId(orderId).orElseThrow();
        if (payment.getPaymentStatus() == PaymentStatus.CANCEL_PENDING) {
            if (result instanceof TossResult.Canceled) {
                payment.cancel(OffsetDateTime.now(clock));
            } else if (result instanceof TossResult.CancelFailed(String code)) {
                payment.failCancel(code, OffsetDateTime.now(clock));
            }
            return payment;
        }
        if (payment.getPaymentStatus() != PaymentStatus.CONFIRMING) {
            return payment;
        }
        switch (result) {
            case TossResult.Approved(TossPaymentResponseVo toss) -> {
                if (isAcceptable(order, payment, toss)) {
                    payment.approve(toss.method(), toss.approvedAt());
                    orderPaymentService.markPaid(orderId);
                } else {
                    log.warn("승인된 결제로 주문을 진행할 수 없어 취소해요: orderId={}", orderId);
                    payment.requireCancel(toss.method(), toss.approvedAt());
                    failOrder(order);
                }
            }
            case TossResult.Unsupported() -> {
                payment.requireCancel(null, null);
                failOrder(order);
            }
            case TossResult.Rejected(String code) -> {
                payment.fail(code);
                failOrder(order);
            }
            case TossResult.Canceled() -> {
                payment.cancel(OffsetDateTime.now(clock));
                failOrder(order);
            }
            case TossResult.CancelFailed(String code) -> { }
            case TossResult.Unknown() -> { }
        }
        return payment;
    }

    /** 취소되는 주문의 결제를 환불 대상으로 남긴다. 주문 취소와 같은 트랜잭션에서 부른다. */
    @Transactional
    void requireRefund(Long orderId) {
        paymentRepository.findByOrderId(orderId)
                .filter(payment -> payment.getPaymentStatus() == PaymentStatus.DONE)
                .ifPresent(PaymentEntity::requireRefund);
    }

    @Transactional(readOnly = true)
    Optional<PaymentEntity> findCancelPending(Long orderId) {
        return paymentRepository.findByOrderId(orderId)
                .filter(payment -> payment.getPaymentStatus() == PaymentStatus.CANCEL_PENDING);
    }

    /**
     * 운영자가 요청한 환불을 시작한다. 취소해야 하는 결제면 작업 기록을 남긴다.
     * 환불이 필요 없는 주문이면 예외.
     */
    @Transactional
    PaymentEntity startRefundRetry(Long orderId) {
        OrderPaymentVo order = orderPaymentService.lockOrder(orderId);
        PaymentEntity payment = paymentRepository.findByOrderId(orderId)
                .filter(found -> found.getPaymentStatus() == PaymentStatus.CANCEL_PENDING
                        || found.getPaymentStatus() == PaymentStatus.CANCELED)
                .orElseThrow(() -> new BusinessException(ErrorCode.REFUND_NOT_REQUIRED));
        if (payment.getPaymentStatus() == PaymentStatus.CANCEL_PENDING) {
            adminAuditService.record(AuditAction.REFUND_RETRY, order.orderNo(), null);
        }
        return payment;
    }

    /** 주문을 취소한 주체. 결제를 진행하지 못해 취소하는 것이면 null. */
    @Transactional
    CanceledBy findCanceledBy(Long orderId) {
        return orderPaymentService.lockOrder(orderId).canceledBy();
    }

    /** 승인 요청 없이 남은 결제 대기 주문을 실패로 바꾼다. */
    @Transactional
    void expire(Long orderId) {
        OrderPaymentVo order = orderPaymentService.lockOrder(orderId);
        if (paymentRepository.findByOrderId(orderId).isEmpty()) {
            failOrder(order);
        }
    }

    private boolean isAcceptable(OrderPaymentVo order, PaymentEntity payment, TossPaymentResponseVo toss) {
        return order.isPending() && toss.totalAmount() == payment.getPaymentAmount()
                && order.orderNo().equals(toss.orderId())
                && payment.getCreatedAt().plus(APPROVAL_LIMIT).isAfter(OffsetDateTime.now(clock));
    }

    private void failOrder(OrderPaymentVo order) {
        if (order.isPending()) {
            orderPaymentService.markFailed(order.orderId());
        }
    }

    @Transactional
    void deleteByOrderIds(List<Long> orderIds) {
        paymentRepository.deleteByOrderIds(orderIds);
    }
}
