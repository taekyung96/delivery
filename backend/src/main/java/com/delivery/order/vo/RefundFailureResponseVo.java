package com.delivery.order.vo;

import java.time.OffsetDateTime;

/**
 * 끝나지 않은 환불의 마지막 실패.
 *
 * @param code   토스 에러 코드. 응답이 없었으면 NO_RESPONSE
 * @param reason 운영자에게 보이는 이유
 */
public record RefundFailureResponseVo(String code, String reason, OffsetDateTime attemptedAt,
        OffsetDateTime nextAttemptAt) {

    static RefundFailureResponseVo from(OrderPaymentRowVo payment) {
        return new RefundFailureResponseVo(payment.refundFailureCode(), reasonOf(payment.refundFailureCode()),
                payment.refundAttemptedAt(), payment.nextRefundAt());
    }

    private static String reasonOf(String code) {
        return switch (code) {
            case "NOT_AVAILABLE_BANK" -> "은행 서비스 시간이 아니라 환불하지 못했어요";
            case "FAILED_REFUND_PROCESS" -> "은행 응답이 늦어 환불하지 못했어요";
            case "FAILED_CARD_COMPANY_RESPONSE" -> "카드사에서 오류가 났어요";
            case "NO_RESPONSE" -> "토스 응답을 받지 못했어요";
            case "PROVIDER_ERROR", "COMMON_ERROR", "FAILED_INTERNAL_SYSTEM_PROCESSING",
                 "FAILED_METHOD_HANDLING_CANCEL", "FORBIDDEN_CONSECUTIVE_REQUEST" ->
                    "토스에 일시적인 오류가 났어요";
            case "EXCEED_MAX_REFUND_DUE" -> "환불할 수 있는 기간이 지났어요. 토스에 문의해 주세요";
            case "EXCEED_CANCEL_LIMIT" -> "취소 한도를 넘었어요. 토스에 문의해 주세요";
            case "FAILED_CLOSED_ACCOUNT_REFUND", "FORBIDDEN_BANK_REFUND_REQUEST" ->
                    "손님 계좌로 입금할 수 없어요. 토스에 문의해 주세요";
            case "UNAUTHORIZED_KEY", "INCORRECT_BASIC_AUTH_FORMAT" -> "토스 키 설정이 올바르지 않아요";
            default -> "토스가 환불을 거절했어요. 토스에 문의해 주세요";
        };
    }
}
