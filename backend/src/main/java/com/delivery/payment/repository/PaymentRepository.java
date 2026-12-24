package com.delivery.payment.repository;

import com.delivery.payment.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 결제 저장·조회.
 */
public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {

    Optional<PaymentEntity> findByOrderId(Long orderId);

    boolean existsByPaymentKey(String paymentKey);
}
