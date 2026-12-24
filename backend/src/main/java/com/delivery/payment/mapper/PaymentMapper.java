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

    /** 승인 결과를 모르는 주문 ID. 최근 것부터 — 계속 확인되지 않는 오래된 건이 새 건을 막지 않게 한다. */
    List<Long> findUnconfirmedOrderIds(@Param("before") OffsetDateTime before, @Param("limit") int limit);

    /**
     * 취소할 때가 된 주문 ID. 오래 기다린 것부터.
     * @param before 아직 취소에 실패한 적이 없는 결제는 이 시각 전에 만든 것만
     */
    List<Long> findDueCancelOrderIds(@Param("now") OffsetDateTime now, @Param("before") OffsetDateTime before,
            @Param("limit") int limit);

    /** 승인 요청 없이 시간이 지난 결제 대기 주문 ID. 오래된 것부터. */
    List<Long> findAbandonedOrderIds(@Param("before") OffsetDateTime before, @Param("limit") int limit);
}
