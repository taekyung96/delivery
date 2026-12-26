package com.delivery.payment.repository;

import com.delivery.payment.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 결제 저장·조회.
 */
public interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {

    Optional<PaymentEntity> findByOrderId(Long orderId);

    boolean existsByPaymentKey(String paymentKey);

    /** 확인 순서만 바꾸므로 버전은 올리지 않는다. */
    @Modifying
    @Query("update PaymentEntity p set p.confirmCheckedAt = :now where p.orderId in :orderIds")
    void markConfirmChecked(@Param("orderIds") List<Long> orderIds, @Param("now") OffsetDateTime now);

    @Modifying
    @Query("delete from PaymentEntity p where p.orderId in :orderIds")
    void deleteByOrderIds(@Param("orderIds") List<Long> orderIds);
}
