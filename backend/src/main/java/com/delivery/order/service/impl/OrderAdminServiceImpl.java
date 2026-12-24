package com.delivery.order.service.impl;

import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.DatePeriod;
import com.delivery.global.util.ExcelUtils;
import com.delivery.global.util.SqlUtils;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.mapper.OrderMapper;
import com.delivery.order.repository.OrderRepository;
import com.delivery.order.service.OrderAdminService;
import com.delivery.order.vo.OrderAdminCountsVo;
import com.delivery.order.vo.OrderAdminDetailResponseVo;
import com.delivery.order.vo.OrderAdminListItemResponseVo;
import com.delivery.order.vo.OrderListItemResponseVo;
import com.delivery.store.service.StoreAdminService;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.UserSummaryVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * 운영자 주문 조회 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderAdminServiceImpl implements OrderAdminService {

    private final OrderMapper orderMapper;
    private final OrderRepository orderRepository;
    private final StoreAdminService storeAdminService;
    private final UserService userService;
    private final CancelReasonLabels cancelReasonLabels;
    private final AdminAuditService auditService;
    private final Clock clock;

    @Override
    public PageResponseVo<OrderAdminListItemResponseVo, OrderAdminCountsVo> listOrders(String status, String q,
            LocalDate from, LocalDate to, int page) {
        String filter = statusFilter(status);
        DatePeriod period = DatePeriod.of(from, to);
        String keywordLike = keywordLike(q);
        OrderAdminCountsVo counts = orderMapper.countOrders(keywordLike, period);
        long totalCount = countOf(counts, filter);
        int safePage = Math.max(page, 0);
        List<OrderAdminListItemResponseVo> items = orderMapper
                .findOrders(filter, keywordLike, null, listPeriod(filter, period), (long) safePage * PageResponseVo.PAGE_SIZE,
                        PageResponseVo.PAGE_SIZE)
                .stream()
                .map(row -> new OrderAdminListItemResponseVo(OrderListItemResponseVo.from(row), row.refundFailed()))
                .toList();
        return PageResponseVo.of(items, safePage, totalCount, counts);
    }

    @Override
    @Transactional
    public byte[] downloadOrders(String status, String q, LocalDate from, LocalDate to) {
        String filter = statusFilter(status);
        DatePeriod period = DatePeriod.of(from, to);
        String keywordLike = keywordLike(q);
        ExcelUtils.requireWithinLimit(countOf(orderMapper.countOrders(keywordLike, period), filter));
        DatePeriod listPeriod = listPeriod(filter, period);
        List<OrderListItemResponseVo> orders = orderMapper
                .findOrders(filter, keywordLike, null, listPeriod, 0, ExcelUtils.MAX_ROWS).stream()
                .map(OrderListItemResponseVo::from)
                .toList();
        String condition = OrderListWorkbook.condition(listPeriod.since() == null ? null : from, to,
                filterLabel(filter), keywordLike != null);
        auditService.record(AuditAction.ORDER_EXCEL_DOWNLOAD, "주문 조회", condition + " · " + orders.size() + "건");
        return OrderListWorkbook.admin(orders);
    }

    private static String statusFilter(String status) {
        return status == null || status.isBlank() ? null : status;
    }

    private static String keywordLike(String q) {
        return q == null || q.isBlank() ? null : SqlUtils.containsPattern(q.trim());
    }

    private static long countOf(OrderAdminCountsVo counts, String filter) {
        return filter == null ? counts.all() : switch (filter) {
            case "PAID" -> counts.paid();
            case "COOKING" -> counts.cooking();
            case "COMPLETED" -> counts.completed();
            case "CLOSED" -> counts.closed();
            case "REFUND_FAILED" -> counts.refundFailed();
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT, "상태 값이 올바르지 않아요");
        };
    }

    /** 화면 필터 이름. countOf가 거른 값만 받는다. */
    private static String filterLabel(String filter) {
        return filter == null ? "전체" : switch (filter) {
            case "PAID" -> "새 주문";
            case "COOKING" -> "조리 중";
            case "COMPLETED" -> "조리 완료";
            case "CLOSED" -> "취소·실패";
            default -> "환불 실패";
        };
    }

    /** 오래된 환불 실패도 놓치지 않게 환불 실패에는 기간을 걸지 않는다. */
    private static DatePeriod listPeriod(String filter, DatePeriod period) {
        return "REFUND_FAILED".equals(filter) ? DatePeriod.ALL : period;
    }

    @Override
    public OrderAdminDetailResponseVo getOrder(Long orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        return OrderAdminDetailResponseVo.of(order, storeAdminService.getStore(order.getStoreId()).store().storeName(),
                userService.findSummary(order.getUserId()).map(UserSummaryVo::userName).orElse(null),
                cancelReasonLabels.find(order), orderMapper.findPayment(orderId));
    }

    @Override
    public List<OrderListItemResponseVo> findRecentOrders(Long storeId, int limit) {
        return orderMapper.findOrders(null, null, storeId, DatePeriod.ALL, 0, limit).stream()
                .map(OrderListItemResponseVo::from)
                .toList();
    }
}
