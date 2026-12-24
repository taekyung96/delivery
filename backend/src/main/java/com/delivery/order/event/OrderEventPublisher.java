package com.delivery.order.event;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 주문 이벤트를 PostgreSQL NOTIFY로 모든 WAS에 알린다 (ADR 0023). 본문에는 ID와 종류만 담는다.
 */
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    static final String CHANNEL = "order_event";

    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher applicationEventPublisher;

    /** 상태 변경 트랜잭션 안에서만 부른다. 커밋돼야 전달되고 롤백되면 버려진다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(Long storeId, Long orderId, OrderEventType type) {
        jdbcTemplate.query("SELECT pg_notify(?, ?)", rs -> { }, CHANNEL,
                storeId + ":" + orderId + ":" + type.name());
    }

    /** 취소를 화면에 알리고, 환불 같은 뒤처리가 이어지게 {@link OrderCanceledEvent}를 발행한다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publishCanceled(Long storeId, Long orderId) {
        publish(storeId, orderId, OrderEventType.ORDER_CANCELED);
        applicationEventPublisher.publishEvent(new OrderCanceledEvent(orderId));
    }
}
