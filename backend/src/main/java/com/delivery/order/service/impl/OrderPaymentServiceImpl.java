package com.delivery.order.service.impl;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.order.entity.OrderEntity;
import com.delivery.order.event.OrderEventPublisher;
import com.delivery.order.event.OrderEventType;
import com.delivery.order.repository.OrderRepository;
import com.delivery.order.service.OrderPaymentService;
import com.delivery.order.vo.OrderPaymentVo;
import com.delivery.store.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

/**
 * 결제용 주문 창구 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class OrderPaymentServiceImpl implements OrderPaymentService {

    private final OrderRepository orderRepository;
    private final OrderEventPublisher eventPublisher;
    private final StoreService storeService;
    private final Clock clock;

    @Override
    public OrderPaymentVo lockMyOrder(Long userId, String orderNo) {
        return toVo(orderRepository.findWithLockByOrderNoAndUserId(orderNo, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND)));
    }

    @Override
    public OrderPaymentVo lockOrder(Long orderId) {
        return toVo(requireLocked(orderId));
    }

    @Override
    public void markPaid(Long orderId) {
        OrderEntity order = requireLocked(orderId);
        order.pay(OffsetDateTime.now(clock));
        eventPublisher.publish(order.getStoreId(), orderId, OrderEventType.ORDER_PAID);
    }

    @Override
    public void markFailed(Long orderId) {
        requireLocked(orderId).failPayment();
    }

    private OrderEntity requireLocked(Long orderId) {
        return orderRepository.findWithLockByOrderId(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
    }

    private OrderPaymentVo toVo(OrderEntity order) {
        return OrderPaymentVo.of(order, storeService.findStoreName(order.getStoreId()));
    }
}
