package com.delivery.order.vo;

import com.delivery.order.entity.OrderEntity;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 주문 진행 기록 1줄.
 *
 * @param type   화면의 점 색을 고르는 값
 * @param detail 조리 시간·취소 사유. 없으면 null
 */
public record OrderProgressResponseVo(Type type, String title, String detail, OffsetDateTime at) {

    public enum Type {
        RECEIVED,
        ACCEPTED,
        COMPLETED,
        CANCELED
    }

    /** 일시가 있는 단계만 시간순으로 만든다. */
    public static List<OrderProgressResponseVo> listOf(OrderEntity order, String cancelReasonLabel) {
        List<OrderProgressResponseVo> steps = new ArrayList<>();
        if (order.getPaidAt() != null) {
            steps.add(new OrderProgressResponseVo(Type.RECEIVED, "주문 접수", null, order.getPaidAt()));
        }
        if (order.getAcceptedAt() != null) {
            String cookTime = order.getExpectedCookMinutes() == null
                    ? null
                    : "조리 " + order.getExpectedCookMinutes() + "분";
            steps.add(new OrderProgressResponseVo(Type.ACCEPTED, "주문 수락", cookTime, order.getAcceptedAt()));
        }
        if (order.getCompletedAt() != null) {
            steps.add(new OrderProgressResponseVo(Type.COMPLETED, "조리 완료", null, order.getCompletedAt()));
        }
        if (order.getCanceledAt() != null) {
            String title = switch (order.getCanceledBy()) {
                case OWNER -> "가게가 거절";
                case CUSTOMER -> "손님이 취소";
                case SYSTEM -> "자동 취소";
            };
            steps.add(new OrderProgressResponseVo(Type.CANCELED, title, cancelReasonLabel, order.getCanceledAt()));
        }
        return steps;
    }
}
