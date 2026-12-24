package com.delivery.order.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.PeriodUtils;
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
import java.time.OffsetDateTime;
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
    private final Clock clock;

    @Override
    public PageResponseVo<OrderAdminListItemResponseVo, OrderAdminCountsVo> listOrders(String status, String q,
            Integer days, int page) {
        String filter = status == null || status.isBlank() ? null : status;
        OffsetDateTime since = PeriodUtils.since(days, clock);
        String keywordLike = q == null || q.isBlank() ? null : SqlUtils.containsPattern(q.trim());
        OrderAdminCountsVo counts = orderMapper.countOrders(keywordLike, since);
        long totalCount = filter == null ? counts.all() : switch (filter) {
            case "PAID" -> counts.paid();
            case "COOKING" -> counts.cooking();
            case "COMPLETED" -> counts.completed();
            case "CLOSED" -> counts.closed();
            case "REFUND_FAILED" -> counts.refundFailed();
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT, "상태 값이 올바르지 않아요");
        };
        int safePage = Math.max(page, 0);
        // 오래된 환불 실패도 놓치지 않게 기간을 걸지 않는다
        OffsetDateTime listSince = "REFUND_FAILED".equals(filter) ? null : since;
        List<OrderAdminListItemResponseVo> items = orderMapper
                .findOrders(filter, keywordLike, null, listSince, (long) safePage * PageResponseVo.PAGE_SIZE,
                        PageResponseVo.PAGE_SIZE)
                .stream()
                .map(row -> new OrderAdminListItemResponseVo(OrderListItemResponseVo.from(row), row.refundFailed()))
                .toList();
        return PageResponseVo.of(items, safePage, totalCount, counts);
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
        return orderMapper.findOrders(null, null, storeId, null, 0, limit).stream()
                .map(OrderListItemResponseVo::from)
                .toList();
    }
}
