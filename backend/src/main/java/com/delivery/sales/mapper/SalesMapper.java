package com.delivery.sales.mapper;

import com.delivery.sales.vo.SalesDailyRowVo;
import com.delivery.sales.vo.SalesHourRowVo;
import com.delivery.sales.vo.SalesMenuRowVo;
import com.delivery.sales.vo.SalesTotalRowVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 가게 매출 집계. 조회 전용. 기간은 [from, to)이고 테스트 주문은 항상 뺀다.
 */
@Mapper
public interface SalesMapper {

    SalesTotalRowVo sumSales(@Param("storeId") Long storeId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    long countRejected(@Param("storeId") Long storeId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    List<SalesDailyRowVo> findDailySales(@Param("storeId") Long storeId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    List<SalesDailyRowVo> findDailyRejected(@Param("storeId") Long storeId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    List<SalesHourRowVo> findHourlySales(@Param("storeId") Long storeId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    /** 금액 큰 순 5개. */
    List<SalesMenuRowVo> findTopMenus(@Param("storeId") Long storeId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    /** 첫 매출의 조리 완료 시각. 매출이 없으면 null. */
    OffsetDateTime findFirstSaleAt(@Param("storeId") Long storeId);
}
