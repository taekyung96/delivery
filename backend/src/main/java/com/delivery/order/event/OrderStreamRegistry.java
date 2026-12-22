package com.delivery.order.event;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 이 WAS에 연결된 주문 알림 화면을 가게별로 관리한다. 연결은 그 WAS에만 있을 수 있어 메모리에 둔다 (ADR 0022).
 */
@Component
public class OrderStreamRegistry {

    /** Access 토큰 수명과 같다. 정지된 계정의 연결이 계속 남지 않게 한다. */
    private static final Duration TIMEOUT = Duration.ofMinutes(30);

    private final Map<Long, Set<SseEmitter>> emittersByStore = new ConcurrentHashMap<>();

    /** 가게의 새 연결을 만든다. 응답 헤더가 바로 나가도록 첫 줄을 보낸다. */
    public SseEmitter subscribe(Long storeId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT.toMillis());
        register(storeId, emitter);
        return emitter;
    }

    void register(Long storeId, SseEmitter emitter) {
        emitter.onCompletion(() -> remove(storeId, emitter));
        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> remove(storeId, emitter));
        // 추가와 빈 목록 제거가 겹치지 않게 둘 다 compute 안에서 한다
        emittersByStore.compute(storeId, (id, emitters) -> {
            Set<SseEmitter> target = emitters != null ? emitters : ConcurrentHashMap.newKeySet();
            target.add(emitter);
            return target;
        });
        send(storeId, emitter, SseEmitter.event().comment("connected"));
    }

    /** 가게의 모든 화면에 이벤트를 보낸다. */
    void send(Long storeId, Long orderId, OrderEventType type) {
        for (SseEmitter emitter : emittersByStore.getOrDefault(storeId, Set.of())) {
            sendAsync(storeId, emitter, SseEmitter.event()
                    .name(type.name())
                    .data(Map.of("orderId", orderId), MediaType.APPLICATION_JSON));
        }
    }

    /** 프록시가 연결을 끊지 않게 모든 화면에 주석 줄을 보낸다. */
    void pingAll() {
        emittersByStore.forEach((storeId, emitters) -> emitters.forEach(
                emitter -> sendAsync(storeId, emitter, SseEmitter.event().comment("ping"))));
    }

    /** 모든 연결을 끝낸다. 화면은 다시 연결하면서 보드를 다시 조회한다. */
    void closeAll() {
        // 가게 단위로 꺼낸 뒤 끝낸다. 그사이 새로 온 구독은 새 목록에 담겨 남는다
        for (Long storeId : emittersByStore.keySet()) {
            Set<SseEmitter> emitters = emittersByStore.remove(storeId);
            if (emitters != null) {
                emitters.forEach(SseEmitter::complete);
            }
        }
    }

    int count(Long storeId) {
        return emittersByStore.getOrDefault(storeId, Set.of()).size();
    }

    // 느린 화면 하나가 다른 화면의 전달과 수신 스레드를 막지 않게 연결마다 따로 보낸다
    private void sendAsync(Long storeId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        Thread.startVirtualThread(() -> send(storeId, emitter, event));
    }

    private void send(Long storeId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IOException | IllegalStateException e) {
            // 화면이 이미 나갔다
            remove(storeId, emitter);
        }
    }

    private void remove(Long storeId, SseEmitter emitter) {
        emittersByStore.computeIfPresent(storeId, (id, emitters) -> {
            emitters.remove(emitter);
            return emitters.isEmpty() ? null : emitters;
        });
    }
}
