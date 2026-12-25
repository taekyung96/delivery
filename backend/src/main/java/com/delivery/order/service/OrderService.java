package com.delivery.order.service;

import com.delivery.order.vo.OrderBoardResponseVo;
import com.delivery.order.vo.OrderDetailResponseVo;
import com.delivery.order.vo.OrderHistoryResponseVo;

import java.time.LocalDate;

/**
 * 사장님 주문 조회·수락·거절·조리 완료·테스트 주문. 로그인한 사장님 가게의 주문만 다룬다 — 가게가 없으면
 * STORE_NOT_FOUND, 없는 주문과 남의 주문은 ORDER_NOT_FOUND, 허용되지 않는 상태 전이는 ORDER_ALREADY_CHANGED.
 */
public interface OrderService {

    /** 신규·조리 중 전부와 오늘(한국 시간) 끝난 주문 최근 50건. 가게가 없으면 빈 보드. */
    OrderBoardResponseVo findBoard(Long ownerUserId);

    /**
     * 내 가게의 끝난(조리 완료·거절·취소) 주문. 가게가 없으면 빈 목록.
     *
     * @param status COMPLETED | CLOSED(거절·취소), 전체면 null
     * @param q      주문번호 부분 검색
     * @param from   한국 날짜. to와 함께 없으면 전체 기간. 합계는 기간만 반영한다
     * @param to     이 날짜까지(포함)
     */
    OrderHistoryResponseVo findHistory(Long ownerUserId, String status, String q, LocalDate from,
            LocalDate to, int page);

    /**
     * findHistory와 같은 조건의 모든 주문 엑셀. 받은 기록을 남긴다. 가게가 없으면 STORE_NOT_FOUND,
     * 10,000건을 넘으면 INVALID_INPUT.
     */
    byte[] downloadHistory(Long ownerUserId, String status, String q, LocalDate from, LocalDate to);

    OrderDetailResponseVo findOrder(Long ownerUserId, Long orderId);

    /** 알림을 구독할 내 가게 ID. 가게가 없으면 STORE_NOT_FOUND. */
    Long findStoreId(Long ownerUserId);

    /** 조리 시간(10~60분, 10분 단위)을 정해 수락한다. */
    OrderDetailResponseVo accept(Long ownerUserId, Long orderId, int cookMinutes);

    /** REJECT_REASON 코드의 사유로 거절한다. */
    OrderDetailResponseVo reject(Long ownerUserId, Long orderId, String reasonCode);

    OrderDetailResponseVo complete(Long ownerUserId, Long orderId);

    /** 판매 중인 첫 메뉴 1개로 연습 주문을 만든다. 판매 중인 메뉴가 없으면 INVALID_INPUT. */
    OrderDetailResponseVo createTestOrder(Long ownerUserId);
}
