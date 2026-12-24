package com.delivery.payment.toss;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 토스 응답을 "승인·거절·취소·모름"으로 나누는 규칙을 가짜 토스 서버로 확인한다.
 */
class TossClientTest {

    private static final String DONE = """
            {"orderId":"20261223-ABCDEF","status":"DONE","totalAmount":18000,"method":"카드",
             "approvedAt":"2026-12-23T10:00:00+09:00","card":{"number":"1234****"}}""";

    private record Reply(int status, String body) {
    }

    private record Received(String method, String path, String authorization, String idempotencyKey, String body) {
    }

    private final Map<String, Reply> replies = new ConcurrentHashMap<>();
    private final List<Received> received = new ArrayList<>();
    private HttpServer server;
    private TossClient client;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            received.add(new Received(exchange.getRequestMethod(), path,
                    exchange.getRequestHeaders().getFirst("Authorization"),
                    exchange.getRequestHeaders().getFirst("Idempotency-Key"),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            Reply reply = replies.getOrDefault(path, new Reply(500, ""));
            byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(reply.status(), body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = new TossClient(new TossProperties("test_sk",
                "http://localhost:" + server.getAddress().getPort()), JsonMapper.builder().build());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private static String error(String code) {
        return "{\"code\":\"" + code + "\",\"message\":\"메시지\"}";
    }

    @Test
    void confirm_sendsKeyAmountAndIdempotencyKey() {
        replies.put("/v1/payments/confirm", new Reply(200, DONE));

        TossResult result = client.confirm("pay-key", "20261223-ABCDEF", 18000);

        assertThat(result).isInstanceOfSatisfying(TossResult.Approved.class, approved -> {
            assertThat(approved.payment().totalAmount()).isEqualTo(18000);
            assertThat(approved.payment().method()).isEqualTo("카드");
        });
        Received request = received.getFirst();
        assertThat(request.authorization()).isEqualTo("Basic "
                + Base64.getEncoder().encodeToString("test_sk:".getBytes(StandardCharsets.UTF_8)));
        assertThat(request.idempotencyKey()).isEqualTo("confirm-20261223-ABCDEF");
        assertThat(request.body()).contains("\"paymentKey\":\"pay-key\"", "\"orderId\":\"20261223-ABCDEF\"",
                "\"amount\":18000");
    }

    @ParameterizedTest
    @CsvSource({"400,Rejected", "401,Rejected", "403,Rejected", "404,Rejected", "408,Unknown", "409,Unknown",
            "429,Unknown", "500,Unknown", "503,Unknown"})
    void confirm_error_isRejectedOnlyWhenCertain(int status, String expected) {
        replies.put("/v1/payments/confirm", new Reply(status, error("SOME_CODE")));

        assertThat(client.confirm("pay-key", "20261223-ABCDEF", 18000).getClass().getSimpleName())
                .isEqualTo(expected);
    }

    @Test
    void confirm_alreadyProcessed_looksUpPayment() {
        replies.put("/v1/payments/confirm", new Reply(400, error("ALREADY_PROCESSED_PAYMENT")));
        replies.put("/v1/payments/pay-key", new Reply(200, DONE));

        assertThat(client.confirm("pay-key", "20261223-ABCDEF", 18000)).isInstanceOf(TossResult.Approved.class);
    }

    @Test
    void confirm_brokenSuccessBody_isUnknown() {
        replies.put("/v1/payments/confirm", new Reply(200, "<html>"));

        assertThat(client.confirm("pay-key", "20261223-ABCDEF", 18000)).isInstanceOf(TossResult.Unknown.class);
    }

    @Test
    void serverDown_isUnknown() {
        server.stop(0);

        assertThat(client.confirm("pay-key", "20261223-ABCDEF", 18000)).isInstanceOf(TossResult.Unknown.class);
    }

    @ParameterizedTest
    @CsvSource({"DONE,Approved", "CANCELED,Canceled", "ABORTED,Rejected", "EXPIRED,Rejected",
            "WAITING_FOR_DEPOSIT,Unsupported", "IN_PROGRESS,Unknown", "READY,Unknown"})
    void find_mapsStatus(String status, String expected) {
        replies.put("/v1/payments/pay-key", new Reply(200, DONE.replace("DONE", status)));

        assertThat(client.find("pay-key").getClass().getSimpleName()).isEqualTo(expected);
    }

    @Test
    void find_error_isUnknown() {
        replies.put("/v1/payments/pay-key", new Reply(404, error("NOT_FOUND_PAYMENT")));

        assertThat(client.find("pay-key")).isInstanceOf(TossResult.Unknown.class);
    }

    @Test
    void cancel_alreadyCanceled_isConfirmedByLookup() {
        replies.put("/v1/payments/pay-key/cancel", new Reply(400, error("ALREADY_CANCELED_PAYMENT")));
        replies.put("/v1/payments/pay-key", new Reply(200, DONE.replace("DONE", "CANCELED")));

        assertThat(client.cancel("pay-key", "사유")).isInstanceOf(TossResult.Canceled.class);
    }

    @ParameterizedTest
    @CsvSource({"403,NOT_AVAILABLE_BANK", "500,FAILED_REFUND_PROCESS"})
    void cancel_error_keepsCode(int status, String code) {
        replies.put("/v1/payments/pay-key/cancel", new Reply(status, error(code)));
        replies.put("/v1/payments/pay-key", new Reply(200, DONE));

        assertThat(client.cancel("pay-key", "사유")).isEqualTo(new TossResult.CancelFailed(code));
    }

    @Test
    void cancel_serverDown_isNoResponse() {
        server.stop(0);

        assertThat(client.cancel("pay-key", "사유")).isEqualTo(new TossResult.CancelFailed("NO_RESPONSE"));
    }
}
