package com.delivery.order.service;

import com.delivery.order.vo.OrderCreateRequestVo;
import com.delivery.order.vo.OrderCreateResponseVo;
import com.delivery.order.vo.OrderCustomerDetailResponseVo;
import com.delivery.order.vo.OrderCustomerListItemResponseVo;
import com.delivery.order.vo.OrderQuoteRequestVo;
import com.delivery.order.vo.OrderQuoteResponseVo;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 손님 주문. 금액은 모두 여기서 지금 메뉴·가게 정보로 계산한다. 남의 주문은 ORDER_NOT_FOUND.
 */
public interface OrderCustomerService {

    /** 장바구니 금액을 계산한다. 저장하지 않는다. */
    OrderQuoteResponseVo quote(OrderQuoteRequestVo request);

    /**
     * 결제 대기 주문을 만든다. 준비 중인 가게는 STORE_CLOSED, 주문할 수 없는 메뉴가 있으면 CART_CHANGED,
     * 최소 주문 금액 미달은 MIN_ORDER_AMOUNT, 화면에서 본 금액과 다르면 ORDER_AMOUNT_CHANGED.
     */
    OrderCreateResponseVo createOrder(Long userId, OrderCreateRequestVo request);

    /** 내 주문 최근 50건. 결제하지 않았거나 실패한 주문은 빼고, 결제 확인 중인 주문은 넣는다. */
    List<OrderCustomerListItemResponseVo> findMyOrders(Long userId);

    /** 탈퇴를 막는 내 주문: 진행 중이거나, 결제 승인·취소가 끝나지 않은 주문. */
    List<OrderCustomerListItemResponseVo> findUnfinishedOrders(Long userId);

    OrderCustomerDetailResponseVo findMyOrder(Long userId, String orderNo);

    /**
     * 가게가 수락하기 전의 내 주문을 CANCEL_REASON 코드의 사유로 취소한다. 결제한 금액은 커밋 뒤에 환불한다.
     * 수락됐거나 이미 끝난 주문은 ORDER_ALREADY_CHANGED.
     *
     * @param memo 사유가 기타일 때만 저장한다
     */
    void cancel(Long userId, String orderNo, String reasonCode, String memo);

    /**
     * 탈퇴하는 손님의 주문을 정리한다. 결제하지 않은 주문은 실패로 끝내고 모든 주문의 주소·연락처를 지운다.
     * 끝나지 않은 주문이 있으면 WITHDRAW_BLOCKED.
     */
    void closeForWithdrawal(Long userId);

    /** 탈퇴한 회원의 주문에 남은 주소·연락처를 지운다. */
    void eraseWithdrawnDeliveryInfo();

    /** 탈퇴한 회원이 기준 일시보다 먼저 만든 주문 ID. 한 번에 최대 500건. */
    List<Long> findWithdrawnOrderIdsBefore(OffsetDateTime before);

    /** 주문과 주문 메뉴를 지운다. 결제와 리뷰는 먼저 지워져 있어야 한다. */
    void deleteOrders(List<Long> orderIds);
}
