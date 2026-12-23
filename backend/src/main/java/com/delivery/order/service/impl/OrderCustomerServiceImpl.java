package com.delivery.order.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.mapper.OrderMapper;
import com.delivery.order.repository.OrderRepository;
import com.delivery.order.service.OrderCustomerService;
import com.delivery.order.vo.OrderCreateRequestVo;
import com.delivery.order.vo.OrderCreateResponseVo;
import com.delivery.order.vo.OrderCustomerDetailResponseVo;
import com.delivery.order.vo.OrderItemResponseVo;
import com.delivery.order.vo.OrderListItemResponseVo;
import com.delivery.order.vo.OrderMenuSummary;
import com.delivery.order.vo.OrderQuoteRequestVo;
import com.delivery.order.vo.OrderQuoteResponseVo;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreDetailResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 손님 주문 구현.
 */
@Service
@RequiredArgsConstructor
public class OrderCustomerServiceImpl implements OrderCustomerService {

    private static final int MY_ORDER_LIMIT = 50;

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderPricer orderPricer;
    private final OrderNoGenerator orderNoGenerator;
    private final StoreService storeService;
    private final CancelReasonLabels cancelReasonLabels;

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
    public List<OrderListItemResponseVo> findMyOrders(Long userId) {
        return orderMapper.findCustomerOrders(userId, MY_ORDER_LIMIT).stream()
                .map(OrderListItemResponseVo::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderCustomerDetailResponseVo findMyOrder(Long userId, String orderNo) {
        OrderEntity order = orderRepository.findByOrderNoAndUserId(orderNo, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        return OrderCustomerDetailResponseVo.of(order, storeService.findStoreName(order.getStoreId()),
                cancelReasonLabels.find(order));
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

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
