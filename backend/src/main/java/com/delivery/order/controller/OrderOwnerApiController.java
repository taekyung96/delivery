package com.delivery.order.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.FileDownload;
import com.delivery.order.event.OrderStreamRegistry;
import com.delivery.order.service.OrderService;
import com.delivery.order.vo.OrderAcceptRequestVo;
import com.delivery.order.vo.OrderBoardResponseVo;
import com.delivery.order.vo.OrderDetailResponseVo;
import com.delivery.order.vo.OrderHistoryResponseVo;
import com.delivery.order.vo.OrderRejectRequestVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;

/**
 * 사장님 주문 API. 로그인한 사장님 가게의 주문만 다룬다.
 */
@RestController
@RequestMapping("/api/owner/orders")
@RequiredArgsConstructor
public class OrderOwnerApiController {

    private final OrderService orderService;
    private final OrderStreamRegistry streamRegistry;

    @GetMapping
    public ApiResponse<OrderBoardResponseVo> getBoard(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(orderService.findBoard(owner.userId()));
    }

    /** 지난 주문 목록. 조회 전용. */
    @GetMapping("/history")
    public ApiResponse<OrderHistoryResponseVo> getHistory(@AuthenticationPrincipal AuthUser owner,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(orderService.findHistory(owner.userId(), status, q, from, to, page));
    }

    /** 지난 주문 엑셀. 조건은 /history와 같고 모든 쪽을 담는다. */
    @GetMapping("/history/file")
    public ResponseEntity<byte[]> downloadHistory(@AuthenticationPrincipal AuthUser owner,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return FileDownload.excel("지난주문.xlsx",
                orderService.downloadHistory(owner.userId(), status, q, from, to));
    }

    /** 내 가게의 주문 알림 스트림(SSE). 이벤트를 받은 화면은 보드를 다시 조회한다. */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> stream(@AuthenticationPrincipal AuthUser owner) {
        Long storeId = orderService.findStoreId(owner.userId());
        // 중간 서버(Next 개발 서버·Nginx)가 모아 두지 않게 한다
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-transform")
                .header("X-Accel-Buffering", "no")
                .body(streamRegistry.subscribe(storeId));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderDetailResponseVo> getOrder(@AuthenticationPrincipal AuthUser owner,
            @PathVariable Long orderId) {
        return ApiResponse.success(orderService.findOrder(owner.userId(), orderId));
    }

    @Idempotent
    @PostMapping("/{orderId}/accept")
    public ApiResponse<OrderDetailResponseVo> accept(@AuthenticationPrincipal AuthUser owner,
            @PathVariable Long orderId, @Valid @RequestBody OrderAcceptRequestVo request) {
        return ApiResponse.success(orderService.accept(owner.userId(), orderId, request.cookMinutes()));
    }

    @Idempotent
    @PostMapping("/{orderId}/reject")
    public ApiResponse<OrderDetailResponseVo> reject(@AuthenticationPrincipal AuthUser owner,
            @PathVariable Long orderId, @Valid @RequestBody OrderRejectRequestVo request) {
        return ApiResponse.success(orderService.reject(owner.userId(), orderId, request.reasonCode()));
    }

    @Idempotent
    @PostMapping("/{orderId}/complete")
    public ApiResponse<OrderDetailResponseVo> complete(@AuthenticationPrincipal AuthUser owner,
            @PathVariable Long orderId) {
        return ApiResponse.success(orderService.complete(owner.userId(), orderId));
    }

    @Idempotent
    @PostMapping("/test")
    public ApiResponse<OrderDetailResponseVo> createTestOrder(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(orderService.createTestOrder(owner.userId()));
    }
}
