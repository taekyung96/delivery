package com.delivery.order.mapper;

import com.delivery.global.util.DatePeriod;
import com.delivery.order.vo.OrderAdminCountsVo;
import com.delivery.order.vo.OrderHistoryCountsVo;
import com.delivery.order.vo.OrderListRowVo;
import com.delivery.order.vo.OrderPaymentRowVo;
import com.delivery.order.vo.OrderSalesVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 운영자·손님 주문 목록과 사장님 지난 주문 조회. 조회 전용. 조건이 null이면 걸지 않는다.
 */
@Mapper
public interface OrderMapper {

    /** 최근 생성순. status는 PAID·COOKING·COMPLETED·CLOSED·REFUND_FAILED. */
    List<OrderListRowVo> findOrders(@Param("status") String status, @Param("keywordLike") String keywordLike,
            @Param("storeId") Long storeId, @Param("period") DatePeriod period, @Param("offset") long offset,
            @Param("limit") int limit);

    /** 주문의 결제. 결제가 없으면 null. */
    OrderPaymentRowVo findPayment(@Param("orderId") Long orderId);

    /** 환불 실패 건수만 기간을 반영하지 않는다. */
    OrderAdminCountsVo countOrders(@Param("keywordLike") String keywordLike, @Param("period") DatePeriod period);

    /**
     * 손님의 주문, 최근 생성순. 결제하지 않았거나 실패한 주문은 빼고, 결제 확인 중인 주문은 넣는다.
     *
     * @param unfinished true면 진행 중이거나 결제 승인·취소가 끝나지 않은 주문만
     */
    List<OrderListRowVo> findCustomerOrders(@Param("userId") Long userId, @Param("unfinished") boolean unfinished,
            @Param("limit") int limit);

    /** 가게의 끝난 주문, 최근 접수순. status는 COMPLETED·CLOSED. */
    List<OrderListRowVo> findHistories(@Param("storeId") Long storeId, @Param("status") String status,
            @Param("keywordLike") String keywordLike, @Param("period") DatePeriod period,
            @Param("offset") long offset, @Param("limit") int limit);

    OrderHistoryCountsVo countHistories(@Param("storeId") Long storeId, @Param("keywordLike") String keywordLike,
            @Param("period") DatePeriod period);

    OrderSalesVo sumSales(@Param("storeId") Long storeId, @Param("period") DatePeriod period);
}
