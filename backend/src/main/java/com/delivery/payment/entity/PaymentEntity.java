package com.delivery.payment.entity;

import com.delivery.global.entity.BaseTimeEntity;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 결제. 주문 1건에 1건이며, 상태는 이 클래스의 메서드로만 바꾼다.
 */
@Entity
@Table(name = "tb_payment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    private Long paymentId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    /** 로그에 남기지 않는다. */
    @Column(name = "payment_key", nullable = false, length = 200)
    private String paymentKey;

    @Column(name = "payment_amount", nullable = false)
    private long paymentAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus;

    @Column(name = "payment_method", length = 30)
    private String paymentMethod;

    @Column(name = "failure_code", length = 100)
    private String failureCode;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Column(name = "canceled_at")
    private OffsetDateTime canceledAt;

    /** 승인 결과를 마지막으로 다시 확인하기 시작한 일시. */
    @Column(name = "confirm_checked_at")
    private OffsetDateTime confirmCheckedAt;

    @Column(name = "cancel_failure_code", length = 100)
    private String cancelFailureCode;

    @Column(name = "cancel_attempted_at")
    private OffsetDateTime cancelAttemptedAt;

    @Column(name = "cancel_failure_count", nullable = false)
    private int cancelFailureCount;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** 토스에 승인을 요청하기 직전의 결제를 만든다. */
    public static PaymentEntity confirming(Long orderId, String paymentKey, long paymentAmount) {
        PaymentEntity payment = new PaymentEntity();
        payment.orderId = orderId;
        payment.paymentKey = paymentKey;
        payment.paymentAmount = paymentAmount;
        payment.paymentStatus = PaymentStatus.CONFIRMING;
        return payment;
    }

    /** 승인을 확정한다. CONFIRMING에서만 가능하다. */
    public void approve(String method, OffsetDateTime approvedAt) {
        requireStatus(PaymentStatus.CONFIRMING);
        this.paymentStatus = PaymentStatus.DONE;
        this.paymentMethod = method;
        this.approvedAt = approvedAt;
    }

    /** 승인되지 않았음을 확정한다. CONFIRMING에서만 가능하다. */
    public void fail(String failureCode) {
        requireStatus(PaymentStatus.CONFIRMING);
        this.paymentStatus = PaymentStatus.FAILED;
        this.failureCode = failureCode;
    }

    /** 승인됐지만 주문을 진행할 수 없어 돌려줘야 한다. CONFIRMING에서만 가능하다. */
    public void requireCancel(String method, OffsetDateTime approvedAt) {
        requireStatus(PaymentStatus.CONFIRMING);
        this.paymentStatus = PaymentStatus.CANCEL_PENDING;
        this.paymentMethod = method;
        this.approvedAt = approvedAt;
    }

    /** 승인된 결제의 주문이 취소돼 돌려줘야 한다. DONE에서만 가능하다. */
    public void requireRefund() {
        requireStatus(PaymentStatus.DONE);
        this.paymentStatus = PaymentStatus.CANCEL_PENDING;
    }

    /** 토스 취소가 끝났다. CONFIRMING·CANCEL_PENDING에서만 가능하다. */
    public void cancel(OffsetDateTime now) {
        if (paymentStatus != PaymentStatus.CONFIRMING) {
            requireStatus(PaymentStatus.CANCEL_PENDING);
        }
        this.paymentStatus = PaymentStatus.CANCELED;
        this.canceledAt = now;
    }

    /** 토스 취소에 실패했다. 다시 시도해야 하므로 CANCEL_PENDING에 머문다. */
    public void failCancel(String failureCode, OffsetDateTime now) {
        requireStatus(PaymentStatus.CANCEL_PENDING);
        this.cancelFailureCode = failureCode;
        this.cancelAttemptedAt = now;
        this.cancelFailureCount++;
    }

    private void requireStatus(PaymentStatus required) {
        if (paymentStatus != required) {
            throw new BusinessException(ErrorCode.ORDER_ALREADY_CHANGED);
        }
    }
}
