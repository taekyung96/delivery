package com.delivery.order.event;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.order.service.OrderService;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 주문 알림 스트림을 실제 서버·DB로 확인한다. 다른 테스트 컨텍스트와 함께 떠 있어 커넥션 풀을 작게 둔다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.hikari.maximum-pool-size=5",
        "spring.datasource.hikari.data-source-properties.ApplicationName=" + OrderStreamIntegrationTest.APP_NAME})
@Tag(TestTags.INTEGRATION)
class OrderStreamIntegrationTest {

    static final String APP_NAME = "order-stream-test";
    private static final String END = "END";

    @LocalServerPort
    private int port;

    @Autowired
    private UserService userService;

    @Autowired
    private StoreService storeService;

    @Autowired
    private MenuService menuService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderEventPublisher publisher;

    @Autowired
    private OrderEventListener listener;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final HttpClient client = HttpClient.newHttpClient();
    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<InputStream> openStreams = new ArrayList<>();

    @BeforeEach
    void awaitListener() throws InterruptedException {
        listener.start();
        awaitListening();
    }

    @AfterEach
    void cleanUp() throws IOException {
        for (InputStream stream : openStreams) {
            stream.close();
        }
        for (Long userId : createdUserIds) {
            String myStores = "SELECT store_id FROM tb_store WHERE owner_user_id = ?";
            jdbcTemplate.update("DELETE FROM tb_order_item WHERE order_id IN "
                    + "(SELECT order_id FROM tb_order WHERE store_id IN (" + myStores + "))", userId);
            jdbcTemplate.update("DELETE FROM tb_order WHERE store_id IN (" + myStores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_menu WHERE store_id IN (" + myStores + ")", userId);
            jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id IN "
                    + "(SELECT store_id FROM tb_store WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM tb_store WHERE owner_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private void awaitListening() throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (!listener.isListening()) {
            assertThat(System.nanoTime()).isLessThan(deadline);
            Thread.sleep(20);
        }
    }

    private Long createOwner() {
        String email = "stream-owner-" + UUID.randomUUID() + "@test.com";
        Long userId = userService.createOwnerWithPassword(email, "OwnerPass1!", "사장님").userId();
        createdUserIds.add(userId);
        return userId;
    }

    private Long createOwnerWithMenu() {
        Long ownerId = createOwner();
        storeService.saveMyStore(ownerId, new StoreSaveRequestVo("가게", Set.of("CHICKEN"), 0L, 0L));
        menuService.createMenu(ownerId, new MenuSaveRequestVo("후라이드", null, 15000L, null, null));
        return ownerId;
    }

    private Long createTestOrder(Long ownerId) {
        return orderService.createTestOrder(ownerId).summary().orderId();
    }

    private HttpResponse<InputStream> requestStream(Long userId, UserRole role) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/api/owner/orders/stream"))
                .header("Accept", "text/event-stream")
                .timeout(Duration.ofSeconds(10));
        if (userId != null) {
            request.header("Cookie", "ACCESS_TOKEN=" + jwtProvider.createAccessToken(userId, role, false));
        }
        HttpResponse<InputStream> response = client.send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
        openStreams.add(response.body());
        return response;
    }

    /** 구독을 열고 받은 이벤트("이름 데이터")를 차례로 담는 큐를 돌려준다. 스트림이 끝나면 END를 담는다. */
    private BlockingQueue<String> subscribe(Long ownerId) throws Exception {
        HttpResponse<InputStream> response = requestStream(ownerId, UserRole.OWNER);
        assertThat(response.statusCode()).isEqualTo(200);
        BlockingQueue<String> events = new LinkedBlockingQueue<>();
        Thread.startVirtualThread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String name = null;
                for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                    if (line.startsWith("event:")) {
                        name = line.substring("event:".length()).strip();
                    } else if (line.startsWith("data:")) {
                        events.add(name + " " + line.substring("data:".length()).strip());
                    }
                }
            } catch (IOException ignored) {
                // 테스트가 스트림을 닫았다
            }
            events.add(END);
        });
        return events;
    }

    private static String next(BlockingQueue<String> events) throws InterruptedException {
        String event = events.poll(10, TimeUnit.SECONDS);
        assertThat(event).as("이벤트 수신").isNotNull();
        return event;
    }

    private static String event(OrderEventType type, Long orderId) {
        return type.name() + " {\"orderId\":" + orderId + "}";
    }

    @Test
    void stateChanges_deliverEvents() throws Exception {
        Long ownerId = createOwnerWithMenu();
        BlockingQueue<String> events = subscribe(ownerId);

        Long first = createTestOrder(ownerId);
        assertThat(next(events)).isEqualTo(event(OrderEventType.ORDER_PAID, first));
        orderService.accept(ownerId, first, 30);
        assertThat(next(events)).isEqualTo(event(OrderEventType.ORDER_ACCEPTED, first));
        orderService.complete(ownerId, first);
        assertThat(next(events)).isEqualTo(event(OrderEventType.ORDER_COMPLETED, first));

        Long second = createTestOrder(ownerId);
        assertThat(next(events)).isEqualTo(event(OrderEventType.ORDER_PAID, second));
        orderService.reject(ownerId, second, "TOO_BUSY");
        assertThat(next(events)).isEqualTo(event(OrderEventType.ORDER_CANCELED, second));
    }

    @Test
    void rolledBackChange_deliversNothing() throws Exception {
        Long ownerId = createOwnerWithMenu();
        BlockingQueue<String> events = subscribe(ownerId);
        Long orderId = createTestOrder(ownerId);
        assertThat(next(events)).isEqualTo(event(OrderEventType.ORDER_PAID, orderId));
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        TransactionTemplate separate = new TransactionTemplate(transactionManager);
        separate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        transaction.executeWithoutResult(status -> {
            orderService.accept(ownerId, orderId, 30);
            status.setRollbackOnly();
        });
        // 저장 시점의 버전 충돌로 롤백되는 경우
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            orderService.accept(ownerId, orderId, 30);
            separate.executeWithoutResult(other -> jdbcTemplate.update(
                    "UPDATE tb_order SET version = version + 1 WHERE order_id = ?", orderId));
        })).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        // 알림은 커밋 순서대로 오므로, 뒤에 커밋한 표식이 처음 받는 이벤트면 앞의 것은 오지 않은 것이다
        Long marker = createTestOrder(ownerId);
        assertThat(next(events)).isEqualTo(event(OrderEventType.ORDER_PAID, marker));
        orderService.reject(ownerId, marker, "TOO_BUSY");
        assertThat(next(events)).isEqualTo(event(OrderEventType.ORDER_CANCELED, marker));
    }

    @Test
    void otherStoresEvent_notDelivered() throws Exception {
        Long ownerA = createOwnerWithMenu();
        Long ownerB = createOwnerWithMenu();
        BlockingQueue<String> eventsA = subscribe(ownerA);
        BlockingQueue<String> eventsB = subscribe(ownerB);

        Long orderB = createTestOrder(ownerB);
        assertThat(next(eventsB)).isEqualTo(event(OrderEventType.ORDER_PAID, orderB));
        Long orderA = createTestOrder(ownerA);

        assertThat(next(eventsA)).isEqualTo(event(OrderEventType.ORDER_PAID, orderA));
        assertThat(eventsA).isEmpty();
    }

    @Test
    void stream_headersPreventBuffering() throws Exception {
        HttpResponse<InputStream> response = requestStream(createOwnerWithMenu(), UserRole.OWNER);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type").orElseThrow()).startsWith("text/event-stream");
        assertThat(response.headers().allValues("Cache-Control")).containsExactly("no-cache, no-transform");
        assertThat(response.headers().firstValue("X-Accel-Buffering")).contains("no");
    }

    @Test
    void stream_onlyForOwnerWithStore() throws Exception {
        Long customerId = userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-" + UUID.randomUUID(),
                "손님");
        createdUserIds.add(customerId);
        String email = "stream-admin-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        Long adminId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email));
        createdUserIds.add(adminId);

        assertThat(requestStream(null, null).statusCode()).isEqualTo(401);
        assertThat(requestStream(customerId, UserRole.CUSTOMER).statusCode()).isEqualTo(403);
        assertThat(requestStream(adminId, UserRole.ADMIN).statusCode()).isEqualTo(403);
        HttpResponse<InputStream> noStore = requestStream(createOwner(), UserRole.OWNER);
        assertThat(noStore.statusCode()).isEqualTo(404);
        assertThat(noStore.headers().firstValue("Content-Type").orElseThrow()).startsWith("application/json");
        assertThat(new String(noStore.body().readAllBytes(), StandardCharsets.UTF_8)).contains("STORE_NOT_FOUND");
    }

    @Test
    void listenerStop_closesStreams_andRestartDeliversAgain() throws Exception {
        Long ownerId = createOwnerWithMenu();
        BlockingQueue<String> before = subscribe(ownerId);

        listener.stop();
        assertThat(next(before)).isEqualTo(END);
        listener.start();
        awaitListening();

        BlockingQueue<String> after = subscribe(ownerId);
        Long orderId = createTestOrder(ownerId);
        assertThat(next(after)).isEqualTo(event(OrderEventType.ORDER_PAID, orderId));
    }

    @Test
    void lostListenConnection_closesStreams_andReconnects() throws Exception {
        Long ownerId = createOwnerWithMenu();
        BlockingQueue<String> before = subscribe(ownerId);

        // 이 테스트 컨텍스트의 LISTEN 커넥션만 끊는다
        List<Boolean> terminated = jdbcTemplate.queryForList("""
                SELECT pg_terminate_backend(pid) FROM pg_stat_activity
                WHERE datname = current_database() AND application_name = ? AND query = 'LISTEN order_event'
                """, Boolean.class, APP_NAME);
        assertThat(terminated).containsExactly(true);
        assertThat(next(before)).isEqualTo(END);
        awaitListening();

        BlockingQueue<String> after = subscribe(ownerId);
        Long orderId = createTestOrder(ownerId);
        assertThat(next(after)).isEqualTo(event(OrderEventType.ORDER_PAID, orderId));
    }
}
