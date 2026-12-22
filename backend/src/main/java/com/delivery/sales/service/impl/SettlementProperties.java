package com.delivery.sales.service.impl;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * 정산 수수료 비율(%). application.yml의 app.settlement.
 */
@ConfigurationProperties(prefix = "app.settlement")
public record SettlementProperties(BigDecimal brokerageFeePercent, BigDecimal paymentFeePercent) {
}
