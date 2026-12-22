package com.delivery.sales.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 정산 내역. settlements는 이번 주부터 지난 주 순서다.
 */
public record SalesSettlementResponseVo(Week next, Rules rules, List<Week> settlements) {

    /** 수수료 비율(%). */
    public record Rules(BigDecimal brokerageFeePercent, BigDecimal paymentFeePercent) {
    }

    /** 월~일 한 주의 정산 계산 결과. */
    public record Week(LocalDate from, LocalDate to, long orderCount, long salesAmount, long brokerageFee,
            long paymentFee, long feeAmount, long settlementAmount, LocalDate payDate, SettlementStatus status,
            String statusLabel) {
    }
}
