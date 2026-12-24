package com.delivery.payment.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 예약 작업이 처리할 주문 조회. 조회 전용.
 */
@Mapper
public interface PaymentMapper {

    /** 결제가 끝나지 않은(승인 확인 중·취소해야 하는) 주문 ID. 최근 것부터 — 계속 실패하는 오래된 건이 새 건을 막지 않게 한다. */
    List<Long> findUnsettledOrderIds(@Param("before") OffsetDateTime before, @Param("limit") int limit);

    /** 승인 요청 없이 시간이 지난 결제 대기 주문 ID. 오래된 것부터. */
    List<Long> findAbandonedOrderIds(@Param("before") OffsetDateTime before, @Param("limit") int limit);
}
