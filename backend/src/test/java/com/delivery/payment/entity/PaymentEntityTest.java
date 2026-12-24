package com.delivery.payment.entity;

import com.delivery.global.exception.BusinessException;
import com.delivery.order.vo.OrderPaymentRowVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 결제 상태 전이.
 */
class PaymentEntityTest {

    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-23T01:00:00Z");

    @ParameterizedTest
    @EnumSource(PaymentStatus.class)
    void orderSideLabel_matchesPaymentStatus(PaymentStatus status) {
        assertThat(new OrderPaymentRowVo(status.name(), null, null, null, null, null).statusLabel()).isEqualTo(status.getLabel());
    }

    private static PaymentEntity paymentIn(PaymentStatus status) {
        PaymentEntity payment = PaymentEntity.confirming(1L, "key", 18000);
        ReflectionTestUtils.setField(payment, "paymentStatus", status);
        return payment;
    }

    @Test
    void confirming_canMoveToEveryResult() {
        PaymentEntity done = paymentIn(PaymentStatus.CONFIRMING);
        done.approve("카드", NOW);
        assertThat(done.getPaymentStatus()).isEqualTo(PaymentStatus.DONE);

        PaymentEntity failed = paymentIn(PaymentStatus.CONFIRMING);
        failed.fail("REJECT_CARD_PAYMENT");
        assertThat(failed.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED);

        PaymentEntity canceled = paymentIn(PaymentStatus.CONFIRMING);
        canceled.requireCancel("카드", NOW);
        assertThat(canceled.getPaymentStatus()).isEqualTo(PaymentStatus.CANCEL_PENDING);
        canceled.cancel(NOW);
        assertThat(canceled.getPaymentStatus()).isEqualTo(PaymentStatus.CANCELED);
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = "CONFIRMING", mode = EnumSource.Mode.EXCLUDE)
    void settledPayment_cannotBeApprovedOrFailed(PaymentStatus status) {
        assertThatThrownBy(() -> paymentIn(status).approve("카드", NOW)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> paymentIn(status).fail("X")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> paymentIn(status).requireCancel("카드", NOW)).isInstanceOf(BusinessException.class);
    }

    @Test
    void done_canBeRefunded() {
        PaymentEntity payment = paymentIn(PaymentStatus.DONE);

        payment.requireRefund();

        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.CANCEL_PENDING);
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = "DONE", mode = EnumSource.Mode.EXCLUDE)
    void refund_blockedUnlessDone(PaymentStatus status) {
        assertThatThrownBy(() -> paymentIn(status).requireRefund()).isInstanceOf(BusinessException.class);
    }

    @Test
    void cancelFailure_keepsLastReasonAndCount() {
        PaymentEntity payment = paymentIn(PaymentStatus.CANCEL_PENDING);

        payment.failCancel("NO_RESPONSE", NOW);
        payment.failCancel("NOT_AVAILABLE_BANK", NOW.plusMinutes(1));

        assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.CANCEL_PENDING);
        assertThat(payment.getCancelFailureCode()).isEqualTo("NOT_AVAILABLE_BANK");
        assertThat(payment.getCancelAttemptedAt()).isEqualTo(NOW.plusMinutes(1));
        assertThat(payment.getCancelFailureCount()).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = "CANCEL_PENDING", mode = EnumSource.Mode.EXCLUDE)
    void cancelFailure_blockedUnlessCancelPending(PaymentStatus status) {
        assertThatThrownBy(() -> paymentIn(status).failCancel("X", NOW)).isInstanceOf(BusinessException.class);
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"DONE", "FAILED", "CANCELED"})
    void cancel_blockedUnlessRequired(PaymentStatus status) {
        assertThatThrownBy(() -> paymentIn(status).cancel(NOW)).isInstanceOf(BusinessException.class);
    }
}
