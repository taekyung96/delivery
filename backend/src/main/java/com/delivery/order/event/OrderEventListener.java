package com.delivery.order.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.PGConnection;
import org.postgresql.PGNotification;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * PostgreSQL LISTEN으로 주문 이벤트를 받아 이 WAS에 연결된 화면에 전달하고, 연결 유지용 ping을 보낸다.
 * WAS마다 각자 해야 하는 일이라 {@code @Scheduled}(ShedLock)를 쓰지 않는다.
 *
 * <p>커넥션 하나를 풀에서 빌려 계속 쓴다. 풀의 최대 수명(maxLifetime)은 사용 중인 커넥션을 닫지 않는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener implements SmartLifecycle {

    /** 알림을 기다리는 한 번의 시간. 종료 요청은 이 간격 안에 반영된다. */
    private static final int WAIT_MILLIS = 1000;
    private static final Duration PING_INTERVAL = Duration.ofSeconds(25);
    private static final Duration RETRY_DELAY = Duration.ofSeconds(5);

    private final DataSource dataSource;
    private final OrderStreamRegistry streamRegistry;

    private Thread thread;
    private volatile CountDownLatch stopSignal;
    private volatile boolean listening;

    @Override
    public synchronized void start() {
        if (thread != null) {
            return;
        }
        CountDownLatch signal = new CountDownLatch(1);
        stopSignal = signal;
        thread = Thread.ofPlatform().daemon().name("order-event-listener").start(() -> run(signal));
    }

    @Override
    public synchronized void stop() {
        if (thread == null) {
            return;
        }
        stopSignal.countDown();
        try {
            // 커넥션이 풀에 돌아간 뒤에 다음 종료 단계로 넘어간다
            thread.join(Duration.ofSeconds(10));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        thread = null;
        streamRegistry.closeAll();
    }

    @Override
    public synchronized boolean isRunning() {
        return thread != null;
    }

    boolean isListening() {
        return listening;
    }

    private void run(CountDownLatch signal) {
        boolean lost = false;
        while (signal.getCount() > 0) {
            try (Connection connection = dataSource.getConnection()) {
                connection.setAutoCommit(true);
                execute(connection, "LISTEN " + OrderEventPublisher.CHANNEL);
                if (lost) {
                    // 끊겨 있던 동안 연결한 화면은 그사이 이벤트를 놓쳤을 수 있어 다시 연결시킨다
                    streamRegistry.closeAll();
                    lost = false;
                }
                listening = true;
                try {
                    receive(connection.unwrap(PGConnection.class), signal);
                } finally {
                    listening = false;
                    // LISTEN 상태로 풀에 돌려주지 않는다
                    execute(connection, "UNLISTEN *");
                }
            } catch (Exception e) {
                if (signal.getCount() == 0) {
                    return;
                }
                log.warn("주문 알림 수신이 끊겨 {}초 뒤 다시 연결해요", RETRY_DELAY.toSeconds(), e);
                lost = true;
                streamRegistry.closeAll();
                await(signal);
            }
        }
    }

    private void receive(PGConnection connection, CountDownLatch signal) throws SQLException {
        long lastPing = System.nanoTime();
        while (signal.getCount() > 0) {
            PGNotification[] notifications = connection.getNotifications(WAIT_MILLIS);
            if (notifications != null) {
                for (PGNotification notification : notifications) {
                    deliver(notification.getParameter());
                }
            }
            if (System.nanoTime() - lastPing >= PING_INTERVAL.toNanos()) {
                streamRegistry.pingAll();
                lastPing = System.nanoTime();
            }
        }
    }

    /** 본문 형식: {@code 가게ID:주문ID:이벤트} */
    private void deliver(String payload) {
        try {
            String[] parts = payload.split(":");
            streamRegistry.send(Long.valueOf(parts[0]), Long.valueOf(parts[1]), OrderEventType.valueOf(parts[2]));
        } catch (RuntimeException e) {
            log.warn("주문 알림 본문을 읽지 못했어요: {}", payload, e);
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static void await(CountDownLatch signal) {
        try {
            signal.await(RETRY_DELAY.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            signal.countDown();
        }
    }
}
