package com.delivery.payment.toss;

import com.delivery.payment.vo.TossPaymentResponseVo;

/**
 * 토스 호출 결과. 돈이 빠져나갔는지 확실한 경우와 모르는 경우를 나눈다.
 */
public sealed interface TossResult {

    /** 승인된 결제다. */
    record Approved(TossPaymentResponseVo payment) implements TossResult {
    }

    /** 승인되지 않은 것이 확실하다. */
    record Rejected(String code) implements TossResult {
    }

    /** 전액 취소된 결제다. */
    record Canceled() implements TossResult {
    }

    /**
     * 취소를 요청했지만 취소되지 않았다.
     * @param code 토스 에러 코드. 응답을 받지 못했으면 NO_RESPONSE
     */
    record CancelFailed(String code) implements TossResult {
    }

    /** 가상계좌 입금 대기처럼 이 서비스가 받지 않는 결제다. */
    record Unsupported() implements TossResult {
    }

    /** 응답이 없거나 토스 쪽 오류라 결과를 모른다. */
    record Unknown() implements TossResult {
    }
}
