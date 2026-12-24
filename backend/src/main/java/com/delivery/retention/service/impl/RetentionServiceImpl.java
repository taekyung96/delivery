package com.delivery.retention.service.impl;

import com.delivery.auth.service.AuthService;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.order.service.OrderCustomerService;
import com.delivery.payment.service.PaymentService;
import com.delivery.retention.service.RetentionService;
import com.delivery.review.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 보관 기간 정리 구현.
 */
@Service
@RequiredArgsConstructor
public class RetentionServiceImpl implements RetentionService {

    private static final int LOGIN_HISTORY_YEARS = 1;
    private static final int ORDER_YEARS = 5;

    private final AuthService authService;
    private final LoginHistoryService loginHistoryService;
    private final OrderCustomerService orderCustomerService;
    private final PaymentService paymentService;
    private final ReviewService reviewService;
    private final Clock clock;

    @Override
    public void eraseWithdrawnDeliveryInfo() {
        orderCustomerService.eraseWithdrawnDeliveryInfo();
    }

    @Override
    @Transactional
    public void deleteOldLoginRecords() {
        loginHistoryService.deleteBefore(OffsetDateTime.now(clock).minusYears(LOGIN_HISTORY_YEARS));
        authService.deleteExpiredTokens();
    }

    @Override
    @Transactional
    public void deleteOldOrders() {
        List<Long> orderIds = orderCustomerService
                .findWithdrawnOrderIdsBefore(OffsetDateTime.now(clock).minusYears(ORDER_YEARS));
        if (orderIds.isEmpty()) {
            return;
        }
        reviewService.deleteByOrderIds(orderIds);
        paymentService.deleteByOrderIds(orderIds);
        orderCustomerService.deleteOrders(orderIds);
    }
}
