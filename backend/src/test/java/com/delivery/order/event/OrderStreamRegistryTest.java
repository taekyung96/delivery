package com.delivery.order.event;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;

class OrderStreamRegistryTest {

    private final OrderStreamRegistry registry = new OrderStreamRegistry();

    /** 보낸 횟수를 세고, broken이면 끊긴 화면처럼 예외를 던진다. */
    private static final class FakeEmitter extends SseEmitter {

        private final AtomicInteger sent = new AtomicInteger();
        private volatile Exception failure;

        @Override
        public void send(SseEventBuilder builder) throws IOException {
            if (failure instanceof IOException io) {
                throw io;
            }
            if (failure instanceof RuntimeException runtime) {
                throw runtime;
            }
            sent.incrementAndGet();
        }
    }

    private static void awaitUntil(BooleanSupplier condition) {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).isLessThan(deadline);
            Thread.onSpinWait();
        }
    }

    @Test
    void deadEmitters_removed_othersStillReceive() {
        FakeEmitter alive = new FakeEmitter();
        FakeEmitter disconnected = new FakeEmitter();
        FakeEmitter completed = new FakeEmitter();
        registry.register(1L, alive);
        registry.register(1L, disconnected);
        registry.register(1L, completed);
        disconnected.failure = new IOException("broken pipe");
        completed.failure = new IllegalStateException("completed");

        registry.send(1L, 10L, OrderEventType.ORDER_PAID);

        // 첫 줄(connected) 1번 + 이벤트 1번
        awaitUntil(() -> alive.sent.get() == 2 && registry.count(1L) == 1);
        registry.pingAll();
        awaitUntil(() -> alive.sent.get() == 3);
    }

    @Test
    void lastEmitterRemoved_thenNewSubscriberStillRegistered() {
        FakeEmitter broken = new FakeEmitter();
        broken.failure = new IOException("broken pipe");
        registry.register(1L, broken);
        assertThat(registry.count(1L)).isZero();

        registry.register(1L, new FakeEmitter());

        assertThat(registry.count(1L)).isEqualTo(1);
    }
}
