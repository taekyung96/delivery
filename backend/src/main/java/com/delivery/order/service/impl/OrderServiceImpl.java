package com.delivery.order.service.impl;

import com.delivery.code.service.CodeService;
import com.delivery.code.vo.CodeResponseVo;
import com.delivery.global.config.ClockConfig;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.order.entity.CanceledBy;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderStatus;
import com.delivery.order.event.OrderEventPublisher;
import com.delivery.order.event.OrderEventType;
import com.delivery.order.repository.OrderRepository;
import com.delivery.order.service.OrderService;
import com.delivery.order.vo.OrderBoardResponseVo;
import com.delivery.order.vo.OrderDetailResponseVo;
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
    private static final String REJECT_REASON_GROUP = "REJECT_REASON";
    private static final String CANCEL_REASON_GROUP = "CANCEL_REASON";

    private final OrderRepository orderRepository;
    private final OrderNoGenerator orderNoGenerator;
    private final OrderEventPublisher eventPublisher;
    private final StoreService storeService;
    private final MenuService menuService;
    private final CodeService codeService;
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
        if (!codeService.isActiveCode(REJECT_REASON_GROUP, reasonCode)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "거절 사유를 다시 선택해 주세요");
        }
        order.reject(reasonCode, now());
        publish(order, OrderEventType.ORDER_CANCELED);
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
                store.storeId(), menu.menuId(), menu.menuName(), menu.menuPrice(), store.deliveryFee(), now()));
        publish(order, OrderEventType.ORDER_PAID);
        return toDetail(order);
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
        return OrderDetailResponseVo.of(order, findCancelReasonLabel(order));
    }

    /** 취소 주체에 맞는 코드 그룹에서 사유 문구를 찾는다. 취소되지 않았으면 null. */
    private String findCancelReasonLabel(OrderEntity order) {
        if (order.getCancelReasonCode() == null) {
            return null;
        }
        String group = order.getCanceledBy() == CanceledBy.OWNER ? REJECT_REASON_GROUP : CANCEL_REASON_GROUP;
        return codeService.findCodes(group).stream()
                .filter(code -> code.code().equals(order.getCancelReasonCode()))
                .map(CodeResponseVo::codeName)
                .findFirst()
                .orElse(null);
    }
}
