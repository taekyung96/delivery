package com.delivery.retention.service;

/**
 * 보관 기간이 지난 개인정보와 기록 정리 (ADR 0047, 0048).
 */
public interface RetentionService {

    /** 탈퇴와 동시에 만들어진 주문에 남은 주소·연락처를 지운다. */
    void eraseWithdrawnDeliveryInfo();

    /** 1년 지난 로그인 이력·사장님 다운로드 기록과 만료된 토큰을 지운다. */
    void deleteOldLoginRecords();

    /** 탈퇴한 회원의 5년 지난 주문을 결제·리뷰와 함께 지운다. */
    void deleteOldOrders();
}
