package com.delivery.payment.toss;

import com.delivery.payment.vo.TossErrorResponseVo;
import com.delivery.payment.vo.TossPaymentResponseVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 토스페이먼츠 API 호출. DB 트랜잭션 밖에서만 부른다. 결제 키와 응답 원문은 로그에 남기지 않는다.
 */
@Slf4j
@Component
public class TossClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(30);
    private static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    private static final String CONFIRM = "승인";
    private static final String CANCEL = "취소";
    /** 4xx지만 승인되지 않았다고 단정할 수 없는 상태 — 시간 초과, 같은 요청 처리 중, 호출 한도. */
    private static final Set<Integer> UNCERTAIN_STATUSES = Set.of(408, 409, 429);

    private final RestClient restClient;
    private final JsonMapper jsonMapper;

    public TossClient(TossProperties properties, JsonMapper jsonMapper) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.jsonMapper = jsonMapper;
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                // 비밀번호 없이 시크릿 키만 쓰는 Basic 인증이다
                .defaultHeaders(headers -> headers.setBasicAuth(properties.secretKey(), ""))
                .build();
    }

    /** 결제를 승인한다. 같은 주문은 몇 번 불러도 한 번만 승인된다. */
    public TossResult confirm(String paymentKey, String orderNo, long amount) {
        TossResult result = send(CONFIRM, restClient.post()
                .uri("/v1/payments/confirm")
                .header(IDEMPOTENCY_KEY, "confirm-" + orderNo)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("paymentKey", paymentKey, "orderId", orderNo, "amount", amount)));
        // 이미 처리된 결제라는 답은 승인됐다는 뜻일 수 있어 조회로 확인한다
        return result instanceof TossResult.Rejected(String code) && "ALREADY_PROCESSED_PAYMENT".equals(code)
                ? find(paymentKey)
                : result;
    }

    /** 결제의 지금 상태를 조회한다. */
    public TossResult find(String paymentKey) {
        return send("조회", restClient.get().uri("/v1/payments/{paymentKey}", paymentKey));
    }

    /**
     * 결제를 전액 취소한다. 전액 취소는 두 번 처리되지 않으므로 호출마다 새 멱등 키를 쓴다 —
     * 토스는 같은 키에 처음 응답(실패 포함)을 그대로 돌려줘 재시도가 되지 않는다.
     * @return Canceled 또는 CancelFailed
     */
    public TossResult cancel(String paymentKey, String reason) {
        TossResult result = send(CANCEL, restClient.post()
                .uri("/v1/payments/{paymentKey}/cancel", paymentKey)
                .header(IDEMPOTENCY_KEY, UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("cancelReason", reason)));
        if (result instanceof TossResult.Canceled || find(paymentKey) instanceof TossResult.Canceled) {
            return new TossResult.Canceled();
        }
        return result instanceof TossResult.CancelFailed ? result : new TossResult.CancelFailed("NO_RESPONSE");
    }

    private TossResult send(String action, RestClient.RequestHeadersSpec<?> request) {
        try {
            return request.exchange((sent, response) -> toResult(action, response.getStatusCode(),
                    response.getBody().readAllBytes()));
        } catch (RuntimeException e) {
            // 예외 메시지에는 결제 키가 든 주소가 있어 종류만 남긴다
            log.warn("토스 {} 응답을 받지 못했어요: {}", action, e.getClass().getSimpleName());
            return new TossResult.Unknown();
        }
    }

    private TossResult toResult(String action, HttpStatusCode status, byte[] body) {
        if (status.is2xxSuccessful()) {
            TossPaymentResponseVo payment = jsonMapper.readValue(body, TossPaymentResponseVo.class);
            return switch (payment.status()) {
                case "DONE" -> new TossResult.Approved(payment);
                case "CANCELED" -> new TossResult.Canceled();
                case "ABORTED", "EXPIRED" -> new TossResult.Rejected(payment.status());
                case "WAITING_FOR_DEPOSIT" -> new TossResult.Unsupported();
                default -> new TossResult.Unknown();
            };
        }
        String code = errorCode(body);
        log.warn("토스 {} 실패: status={}, code={}", action, status.value(), code);
        if (CANCEL.equals(action)) {
            return new TossResult.CancelFailed(code);
        }
        // 조회 요청이 거절된 것은 결제가 거절된 것이 아니다
        return CONFIRM.equals(action) && status.is4xxClientError() && !UNCERTAIN_STATUSES.contains(status.value())
                ? new TossResult.Rejected(code)
                : new TossResult.Unknown();
    }

    private String errorCode(byte[] body) {
        try {
            String code = jsonMapper.readValue(body, TossErrorResponseVo.class).code();
            return code == null ? "UNKNOWN" : code;
        } catch (JacksonException e) {
            return "UNKNOWN";
        }
    }
}
