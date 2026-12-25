package com.delivery.order.service.impl;

import com.delivery.audit.entity.OwnerDownloadType;
import com.delivery.audit.service.OwnerDownloadLogService;
import com.delivery.code.service.CodeService;
import com.delivery.global.config.ClockConfig;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.DatePeriod;
import com.delivery.global.util.ExcelUtils;
import com.delivery.global.util.SqlUtils;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuOptionGroupResponseVo;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderItemOptionEntity;
import com.delivery.order.entity.OrderStatus;
import com.delivery.order.event.OrderEventPublisher;
import com.delivery.order.event.OrderEventType;
import com.delivery.order.mapper.OrderMapper;
import com.delivery.order.repository.OrderRepository;
import com.delivery.order.service.OrderService;
import com.delivery.order.vo.OrderBoardResponseVo;
import com.delivery.order.vo.OrderDetailResponseVo;
import com.delivery.order.vo.OrderHistoryCountsVo;
import com.delivery.order.vo.OrderHistoryResponseVo;
import com.delivery.order.vo.OrderListItemResponseVo;
import com.delivery.order.vo.OrderSalesVo;
import com.delivery.order.vo.OrderSummaryResponseVo;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreDetailResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

/**
 * 사장님 주문 조회·상태 변경 구현.
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final Set<Integer> COOK_MINUTES = Set.of(10, 20, 30, 40, 50, 60);
    private static final int DEFAULT_COOK_MINUTES = 30;
    private static final int FINISHED_LIMIT = 50;

    private final OrderRepository orderRepository;
    private final OrderNoGenerator orderNoGenerator;
    private final OrderEventPublisher eventPublisher;
    private final StoreService storeService;
    private final MenuService menuService;
    private final CodeService codeService;
    private final CancelReasonLabels cancelReasonLabels;
    private final OrderMapper orderMapper;
    private final OwnerDownloadLogService downloadLogService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public OrderBoardResponseVo findBoard(Long ownerUserId) {
        return storeService.findMyStore(ownerUserId)
                .map(store -> findBoardOfStore(store.storeId()))
                .orElseGet(() -> new OrderBoardResponseVo(List.of(), List.of(), List.of(), DEFAULT_COOK_MINUTES,
                        false));
    }

    @Override
    @Transactional(readOnly = true)
    public OrderHistoryResponseVo findHistory(Long ownerUserId, String status, String q, LocalDate from,
            LocalDate to, int page) {
        String filter = historyFilter(status);
        DatePeriod period = DatePeriod.of(from, to);
        String keywordLike = keywordLike(q);
        int safePage = Math.max(page, 0);
        Long storeId = storeService.findMyStore(ownerUserId).map(StoreDetailResponseVo::storeId).orElse(null);
        OrderHistoryCountsVo counts = storeId == null
                ? new OrderHistoryCountsVo(0, 0, 0)
                : orderMapper.countHistories(storeId, keywordLike, period);
        long totalCount = countOf(counts, filter);
        if (storeId == null) {
            return new OrderHistoryResponseVo(PageResponseVo.of(List.of(), safePage, 0, counts),
                    new OrderSalesVo(0, 0));
        }
        List<OrderListItemResponseVo> items = orderMapper
                .findHistories(storeId, filter, keywordLike, period, (long) safePage * PageResponseVo.PAGE_SIZE,
                        PageResponseVo.PAGE_SIZE)
                .stream()
                .map(OrderListItemResponseVo::from)
                .toList();
        return new OrderHistoryResponseVo(PageResponseVo.of(items, safePage, totalCount, counts),
                orderMapper.sumSales(storeId, period));
    }

    @Override
    @Transactional
    public byte[] downloadHistory(Long ownerUserId, String status, String q, LocalDate from, LocalDate to) {
        String filter = historyFilter(status);
        DatePeriod period = DatePeriod.of(from, to);
        String keywordLike = keywordLike(q);
        Long storeId = requireStore(ownerUserId).storeId();
        ExcelUtils.requireWithinLimit(countOf(orderMapper.countHistories(storeId, keywordLike, period), filter));
        List<OrderListItemResponseVo> orders = orderMapper
                .findHistories(storeId, filter, keywordLike, period, 0, ExcelUtils.MAX_ROWS).stream()
                .map(OrderListItemResponseVo::from)
                .toList();
        String statusLabel = filter == null ? "전체" : "COMPLETED".equals(filter) ? "조리 완료" : "거절·취소";
        downloadLogService.record(ownerUserId, OwnerDownloadType.ORDER_HISTORY,
                OrderListWorkbook.condition(from, to, statusLabel, keywordLike != null), orders.size());
        return OrderListWorkbook.history(orders);
    }

    private static String historyFilter(String status) {
        return status == null || status.isBlank() ? null : status;
    }

    private static String keywordLike(String q) {
        return q == null || q.isBlank() ? null : SqlUtils.containsPattern(q.trim());
    }

    private static long countOf(OrderHistoryCountsVo counts, String filter) {
        return filter == null ? counts.all() : switch (filter) {
            case "COMPLETED" -> counts.completed();
            case "CLOSED" -> counts.closed();
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT, "상태 값이 올바르지 않아요");
        };
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDetailResponseVo findOrder(Long ownerUserId, Long orderId) {
        return toDetail(requireOrder(ownerUserId, orderId));
    }

    @Override
    @Transactional(readOnly = true)
    public Long findStoreId(Long ownerUserId) {
        return requireStore(ownerUserId).storeId();
    }

    @Override
    @Transactional
    public OrderDetailResponseVo accept(Long ownerUserId, Long orderId, int cookMinutes) {
        if (!COOK_MINUTES.contains(cookMinutes)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "조리 시간은 10~60분 중에서 골라 주세요");
        }
        OrderEntity order = requireOrder(ownerUserId, orderId);
        order.accept(cookMinutes, now());
        publish(order, OrderEventType.ORDER_ACCEPTED);
        return toDetail(order);
    }

    @Override
    @Transactional
    public OrderDetailResponseVo reject(Long ownerUserId, Long orderId, String reasonCode) {
        OrderEntity order = requireOrder(ownerUserId, orderId);
        if (!codeService.isActiveCode(CancelReasonLabels.REJECT_REASON_GROUP, reasonCode)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "거절 사유를 다시 선택해 주세요");
        }
        order.reject(reasonCode, now());
        eventPublisher.publishCanceled(order.getStoreId(), order.getOrderId());
        return toDetail(order);
    }

    @Override
    @Transactional
    public OrderDetailResponseVo complete(Long ownerUserId, Long orderId) {
        OrderEntity order = requireOrder(ownerUserId, orderId);
        order.complete(now());
        publish(order, OrderEventType.ORDER_COMPLETED);
        return toDetail(order);
    }

    @Override
    @Transactional
    public OrderDetailResponseVo createTestOrder(Long ownerUserId) {
        StoreDetailResponseVo store = requireStore(ownerUserId);
        MenuItemResponseVo menu = menuService.findMyMenus(ownerUserId).stream()
                .filter(item -> !item.soldOut())
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT,
                        "판매 중인 메뉴가 있어야 테스트 주문을 보낼 수 있어요"));
        OrderEntity order = orderRepository.save(OrderEntity.createTest(orderNoGenerator.generate(), ownerUserId,
                store.storeId(), menu.menuId(), menu.menuName(), menu.menuPrice(), requiredOptions(menu),
                store.deliveryFee(), now()));
        publish(order, OrderEventType.ORDER_PAID);
        return toDetail(order);
    }

    /** 필수 그룹마다 품절이 아닌 첫 선택지. 모두 품절인 그룹은 건너뛴다. */
    private static List<OrderItemOptionEntity.SelectedOption> requiredOptions(MenuItemResponseVo menu) {
        return menu.optionGroups().stream()
                .filter(MenuOptionGroupResponseVo::required)
                .flatMap(group -> group.options().stream()
                        .filter(option -> !option.soldOut())
                        .limit(1)
                        .map(option -> new OrderItemOptionEntity.SelectedOption(group.optionGroupName(),
                                option.optionName(), option.extraAmount())))
                .toList();
    }

    private void publish(OrderEntity order, OrderEventType type) {
        eventPublisher.publish(order.getStoreId(), order.getOrderId(), type);
    }

    private OrderBoardResponseVo findBoardOfStore(Long storeId) {
        List<OrderSummaryResponseVo> newOrders = toSummaries(orderRepository.findByStatusWithItems(storeId,
                OrderStatus.PAID, Sort.by(Sort.Direction.DESC, "paidAt", "orderId")));
        List<OrderSummaryResponseVo> cookingOrders = toSummaries(orderRepository.findByStatusWithItems(storeId,
                OrderStatus.COOKING, Sort.by(Sort.Direction.ASC, "acceptedAt", "orderId")));

        // "오늘"은 한국 달력 날짜다
        LocalDate today = LocalDate.ofInstant(clock.instant(), ClockConfig.SERVICE_ZONE);
        List<Long> finishedIds = orderRepository.findFinishedIds(storeId, startOfDay(today),
                startOfDay(today.plusDays(1)), Limit.of(FINISHED_LIMIT));
        List<OrderSummaryResponseVo> doneOrders = toSummaries(orderRepository.findFinishedWithItems(finishedIds));

        int defaultCookMinutes = orderRepository.findFirstByStoreIdAndAcceptedAtIsNotNullOrderByAcceptedAtDesc(storeId)
                .map(OrderEntity::getExpectedCookMinutes)
                .orElse(DEFAULT_COOK_MINUTES);
        return new OrderBoardResponseVo(newOrders, cookingOrders, doneOrders, defaultCookMinutes,
                orderRepository.existsByStoreIdAndPaidAtIsNotNull(storeId));
    }

    private static OffsetDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay(ClockConfig.SERVICE_ZONE).toOffsetDateTime();
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    private StoreDetailResponseVo requireStore(Long ownerUserId) {
        return storeService.findMyStore(ownerUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND));
    }

    private OrderEntity requireOrder(Long ownerUserId, Long orderId) {
        Long storeId = requireStore(ownerUserId).storeId();
        return orderRepository.findByOrderIdAndStoreIdWithItems(orderId, storeId)
                .filter(OrderEntity::isVisibleToOwner)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
    }

    private static List<OrderSummaryResponseVo> toSummaries(List<OrderEntity> orders) {
        return orders.stream().map(OrderSummaryResponseVo::from).toList();
    }

    private OrderDetailResponseVo toDetail(OrderEntity order) {
        return OrderDetailResponseVo.of(order, cancelReasonLabels.find(order));
    }
}
