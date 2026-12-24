package com.delivery.order.service.impl;

import com.delivery.code.service.CodeService;
import com.delivery.file.service.FileService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.FileUrls;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderStatus;
import com.delivery.order.event.OrderEventPublisher;
import com.delivery.order.mapper.OrderMapper;
import com.delivery.order.repository.OrderRepository;
import com.delivery.order.service.OrderCustomerService;
import com.delivery.order.vo.OrderCreateRequestVo;
import com.delivery.order.vo.OrderCreateResponseVo;
import com.delivery.order.vo.OrderCustomerDetailResponseVo;
import com.delivery.order.vo.OrderCustomerListItemResponseVo;
import com.delivery.order.vo.OrderItemResponseVo;
import com.delivery.order.vo.OrderListItemResponseVo;
import com.delivery.order.vo.OrderListRowVo;
import com.delivery.order.vo.OrderMenuSummary;
import com.delivery.order.vo.OrderQuoteRequestVo;
import com.delivery.order.vo.OrderQuoteResponseVo;
import com.delivery.order.vo.RefundStatus;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreDetailResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.delivery.global.util.TextUtils.blankToNull;

/**
 * 손님 주문 구현.
 */
@Service
@RequiredArgsConstructor
public class OrderCustomerServiceImpl implements OrderCustomerService {

    private static final int MY_ORDER_LIMIT = 50;
    private static final int DELETE_LIMIT = 500;
    /** 직접 적은 내용을 함께 받는 취소 사유 코드. */
    private static final String ETC_REASON = "ETC";

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderPricer orderPricer;
    private final OrderNoGenerator orderNoGenerator;
    private final StoreService storeService;
    private final CancelReasonLabels cancelReasonLabels;
    private final CodeService codeService;
    private final FileService fileService;
    private final OrderEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public OrderQuoteResponseVo quote(OrderQuoteRequestVo request) {
        StoreDetailResponseVo store = storeService.requireCustomerStore(request.storeId());
        List<OrderPricer.Line> lines = orderPricer.price(store.storeId(), request.items());
        long menuAmount = menuAmount(lines);
        long shortage = Math.max(store.minOrderAmount() - menuAmount, 0);
        boolean orderable = store.open() && !lines.isEmpty() && shortage == 0
                && lines.stream().allMatch(line -> line.unavailableReason() == null);
        return new OrderQuoteResponseVo(store, lines.stream().map(OrderCustomerServiceImpl::toItem).toList(),
                menuAmount, store.deliveryFee(), menuAmount + store.deliveryFee(), shortage, orderable);
    }

    @Override
    @Transactional
    public OrderCreateResponseVo createOrder(Long userId, OrderCreateRequestVo request) {
        StoreDetailResponseVo store = storeService.requireCustomerStore(request.storeId());
        if (!store.open()) {
            throw new BusinessException(ErrorCode.STORE_CLOSED);
        }
        List<OrderPricer.Line> lines = orderPricer.price(store.storeId(), request.items());
        if (lines.stream().anyMatch(line -> line.unavailableReason() != null)) {
            throw new BusinessException(ErrorCode.CART_CHANGED);
        }
        if (menuAmount(lines) < store.minOrderAmount()) {
            throw new BusinessException(ErrorCode.MIN_ORDER_AMOUNT);
        }
        OrderEntity order = OrderEntity.createPending(orderNoGenerator.generate(), userId, store.storeId(),
                store.deliveryFee(), request.receiverPhone(), request.deliveryAddress().trim(),
                blankToNull(request.deliveryAddressDetail()), blankToNull(request.requestMemo()));
        lines.forEach(line -> order.addItem(line.menu().menuId(), line.menu().menuName(), line.menu().menuPrice(),
                line.options(), line.request().quantity()));
        if (order.getTotalAmount() != request.expectedTotalAmount()) {
            throw new BusinessException(ErrorCode.ORDER_AMOUNT_CHANGED);
        }
        orderRepository.save(order);
        OrderPricer.Line first = lines.getFirst();
        return new OrderCreateResponseVo(order.getOrderNo(),
                OrderMenuSummary.of(first.menu().menuName(), first.request().quantity(), lines.size()),
                order.getTotalAmount());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderCustomerListItemResponseVo> findMyOrders(Long userId) {
        return toListItems(orderMapper.findCustomerOrders(userId, false, MY_ORDER_LIMIT));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderCustomerListItemResponseVo> findUnfinishedOrders(Long userId) {
        return toListItems(orderMapper.findCustomerOrders(userId, true, MY_ORDER_LIMIT));
    }

    private List<OrderCustomerListItemResponseVo> toListItems(List<OrderListRowVo> rows) {
        Map<Long, Long> imageFileIds = fileService.findActiveFileIds(rows.stream()
                .map(OrderListRowVo::storeImageGroupId)
                .filter(Objects::nonNull)
                .distinct()
                .toList());
        return rows.stream()
                .map(row -> new OrderCustomerListItemResponseVo(OrderListItemResponseVo.from(row),
                        RefundStatus.of(row.paymentStatus()),
                        FileUrls.of(row.storeImageGroupId() == null
                                ? null
                                : imageFileIds.get(row.storeImageGroupId()))))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderCustomerDetailResponseVo findMyOrder(Long userId, String orderNo) {
        OrderEntity order = orderRepository.findByOrderNoAndUserId(orderNo, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        return OrderCustomerDetailResponseVo.of(order, storeService.findStoreName(order.getStoreId()),
                cancelReasonLabels.find(order), orderMapper.findPayment(order.getOrderId()));
    }

    @Override
    @Transactional
    public void cancel(Long userId, String orderNo, String reasonCode, String memo) {
        OrderEntity order = orderRepository.findByOrderNoAndUserId(orderNo, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        if (!codeService.isActiveCode(CancelReasonLabels.CANCEL_REASON_GROUP, reasonCode)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "취소 사유를 다시 선택해 주세요");
        }
        order.cancelByCustomer(reasonCode, ETC_REASON.equals(reasonCode) ? blankToNull(memo) : null,
                OffsetDateTime.now(clock));
        eventPublisher.publishCanceled(order.getStoreId(), order.getOrderId());
    }

    @Override
    @Transactional
    public void closeForWithdrawal(Long userId) {
        // 결제 승인도 주문 행을 먼저 잠근다 — 잠근 뒤에 확인해야 그 사이 시작된 결제를 놓치지 않는다
        List<OrderEntity> orders = orderRepository.findWithLockByUserId(userId);
        if (!orderMapper.findCustomerOrders(userId, true, 1).isEmpty()) {
            throw new BusinessException(ErrorCode.WITHDRAW_BLOCKED);
        }
        orders.stream().filter(order -> order.getOrderStatus() == OrderStatus.PAYMENT_PENDING)
                .forEach(OrderEntity::failPayment);
        orders.forEach(OrderEntity::eraseCustomerInput);
    }

    @Override
    @Transactional
    public void eraseWithdrawnDeliveryInfo() {
        orderRepository.findWithdrawnWithDeliveryInfo().forEach(OrderEntity::eraseCustomerInput);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findWithdrawnOrderIdsBefore(OffsetDateTime before) {
        return orderRepository.findWithdrawnIdsBefore(before, Limit.of(DELETE_LIMIT));
    }

    @Override
    @Transactional
    public void deleteOrders(List<Long> orderIds) {
        orderRepository.deleteItemOptions(orderIds);
        orderRepository.deleteItems(orderIds);
        orderRepository.deleteOrders(orderIds);
    }

    private static long menuAmount(List<OrderPricer.Line> lines) {
        return lines.stream().mapToLong(OrderPricer.Line::amount).sum();
    }

    private static OrderQuoteResponseVo.Item toItem(OrderPricer.Line line) {
        return new OrderQuoteResponseVo.Item(line.request().menuId(),
                line.menu() == null ? null : line.menu().menuName(),
                line.menu() == null ? null : line.menu().imageUrl(),
                line.options().stream()
                        .map(option -> new OrderItemResponseVo.Option(option.optionGroupName(), option.optionName(),
                                option.extraAmount()))
                        .toList(),
                line.request().quantity(), line.amount(), line.unavailableReason());
    }
}
