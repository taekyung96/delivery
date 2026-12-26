package com.delivery.retention.service.impl;

import com.delivery.audit.service.OwnerDownloadLogService;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.file.service.FileService;
import com.delivery.global.idempotency.IdempotencyKeyStore;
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

    /** 접속 IP가 든 이력의 보관 기간 */
    private static final int ACCESS_RECORD_YEARS = 1;
    private static final int ORDER_YEARS = 5;
    private static final int IDEMPOTENCY_KEY_HOURS = 24;
    private static final int UNUSED_FILE_DAYS = 1;

    private final AuthService authService;
    private final LoginHistoryService loginHistoryService;
    private final OwnerDownloadLogService ownerDownloadLogService;
    private final OrderCustomerService orderCustomerService;
    private final PaymentService paymentService;
    private final ReviewService reviewService;
    private final IdempotencyKeyStore idempotencyKeyStore;
    private final FileService fileService;
    private final Clock clock;

    @Override
    public void eraseWithdrawnDeliveryInfo() {
        orderCustomerService.eraseWithdrawnDeliveryInfo();
    }

    @Override
    @Transactional
    public void deleteOldLoginRecords() {
        OffsetDateTime before = OffsetDateTime.now(clock).minusYears(ACCESS_RECORD_YEARS);
        loginHistoryService.deleteBefore(before);
        ownerDownloadLogService.deleteBefore(before);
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

    @Override
    public void deleteOldIdempotencyKeys() {
        idempotencyKeyStore.deleteBefore(OffsetDateTime.now(clock).minusHours(IDEMPOTENCY_KEY_HOURS));
    }

    @Override
    public void deleteUnusedFiles() {
        fileService.deleteUnusedBefore(OffsetDateTime.now(clock).minusDays(UNUSED_FILE_DAYS));
    }
}
