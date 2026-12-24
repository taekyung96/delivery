package com.delivery.order.entity;

import com.delivery.global.crypto.EncryptConverter;
import com.delivery.global.entity.BaseTimeEntity;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 주문. 주문 시점의 금액·배송지를 복사해 두며, 상태는 이 클래스의 메서드로만 바꾼다.
 */
@Entity
@Table(name = "tb_order")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "order_no", nullable = false, length = 30)
    private String orderNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "menu_amount", nullable = false)
    private long menuAmount;

    @Column(name = "delivery_fee", nullable = false)
    private long deliveryFee;

    @Column(name = "total_amount", nullable = false)
    private long totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false, length = 30)
    private OrderStatus orderStatus;

    @Column(name = "cancel_reason_code", length = 30)
    private String cancelReasonCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "canceled_by", length = 20)
    private CanceledBy canceledBy;

    @Column(name = "canceled_at")
    private OffsetDateTime canceledAt;

    /** 로그에 남기지 않는다. */
    @Column(name = "cancel_reason_memo", length = 100)
    private String cancelReasonMemo;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "receiver_phone_enc")
    private String receiverPhone;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "delivery_address_enc")
    private String deliveryAddress;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "delivery_address_detail_enc")
    private String deliveryAddressDetail;

    @Column(name = "request_memo", length = 200)
    private String requestMemo;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    @Column(name = "accepted_at")
    private OffsetDateTime acceptedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @Column(name = "expected_cook_minutes")
    private Integer expectedCookMinutes;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "test_order_yn", nullable = false)
    private boolean testOrder;

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("orderItemId asc")
    private List<OrderItemEntity> items = new ArrayList<>();

    /**
     * 사장님이 보내는 연습 주문을 결제 완료 상태로 만든다. 메뉴 1개를 1개 담고 금액은 여기서 계산한다.
     */
    public static OrderEntity createTest(String orderNo, Long ownerUserId, Long storeId, Long menuId,
            String menuName, long menuPrice, List<OrderItemOptionEntity.SelectedOption> options, long deliveryFee,
            OffsetDateTime now) {
        OrderEntity order = new OrderEntity();
        order.orderNo = orderNo;
        order.userId = ownerUserId;
        order.storeId = storeId;
        order.items.add(new OrderItemEntity(order, menuId, menuName, menuPrice, options, 1));
        order.menuAmount = order.items.stream().mapToLong(OrderItemEntity::getLineAmount).sum();
        order.deliveryFee = deliveryFee;
        order.totalAmount = order.menuAmount + deliveryFee;
        order.orderStatus = OrderStatus.PAID;
        order.paidAt = now;
        order.receiverPhone = "010-0000-0000";
        order.deliveryAddress = "테스트시 연습구 가짜로 000";
        order.deliveryAddressDetail = "테스트 주문용 주소";
        order.requestMemo = "테스트 주문이에요";
        order.testOrder = true;
        return order;
    }

    /** 손님이 만든 결제 대기 주문. 메뉴는 {@link #addItem}으로 담는다. */
    public static OrderEntity createPending(String orderNo, Long userId, Long storeId, long deliveryFee,
            String receiverPhone, String deliveryAddress, String deliveryAddressDetail, String requestMemo) {
        OrderEntity order = new OrderEntity();
        order.orderNo = orderNo;
        order.userId = userId;
        order.storeId = storeId;
        order.deliveryFee = deliveryFee;
        order.totalAmount = deliveryFee;
        order.orderStatus = OrderStatus.PAYMENT_PENDING;
        order.receiverPhone = receiverPhone;
        order.deliveryAddress = deliveryAddress;
        order.deliveryAddressDetail = deliveryAddressDetail;
        order.requestMemo = requestMemo;
        return order;
    }

    /** 메뉴 1줄을 담고 금액을 다시 계산한다. PAYMENT_PENDING에서만 가능하다. */
    public void addItem(Long menuId, String menuName, long menuPrice,
            List<OrderItemOptionEntity.SelectedOption> options, int quantity) {
        requireStatus(OrderStatus.PAYMENT_PENDING);
        items.add(new OrderItemEntity(this, menuId, menuName, menuPrice, options, quantity));
        this.menuAmount = items.stream().mapToLong(OrderItemEntity::getLineAmount).sum();
        this.totalAmount = menuAmount + deliveryFee;
    }

    /** 결제가 승인됐다. PAYMENT_PENDING에서만 가능하다. */
    public void pay(OffsetDateTime now) {
        requireStatus(OrderStatus.PAYMENT_PENDING);
        this.orderStatus = OrderStatus.PAID;
        this.paidAt = now;
    }

    /** 결제에 실패했거나 결제하지 않고 시간이 지났다. PAYMENT_PENDING에서만 가능하다. */
    public void failPayment() {
        requireStatus(OrderStatus.PAYMENT_PENDING);
        this.orderStatus = OrderStatus.FAILED;
    }

    /** 주문을 수락하고 조리를 시작한다. PAID에서만 가능하다. */
    public void accept(int cookMinutes, OffsetDateTime now) {
        requireStatus(OrderStatus.PAID);
        this.orderStatus = OrderStatus.COOKING;
        this.expectedCookMinutes = cookMinutes;
        this.acceptedAt = now;
    }

    /** 가게가 주문을 거절한다. PAID에서만 가능하다. */
    public void reject(String reasonCode, OffsetDateTime now) {
        cancel(CanceledBy.OWNER, reasonCode, now);
    }

    /**
     * 손님이 주문을 취소한다. 가게가 수락하기 전(PAID)에만 가능하다.
     *
     * @param memo 직접 적은 사유. 없으면 null
     */
    public void cancelByCustomer(String reasonCode, String memo, OffsetDateTime now) {
        cancel(CanceledBy.CUSTOMER, reasonCode, now);
        this.cancelReasonMemo = memo;
    }

    private void cancel(CanceledBy by, String reasonCode, OffsetDateTime now) {
        requireStatus(OrderStatus.PAID);
        this.orderStatus = OrderStatus.CANCELED;
        this.canceledBy = by;
        this.cancelReasonCode = reasonCode;
        this.canceledAt = now;
    }

    /** 조리를 마친다. COOKING에서만 가능하다. */
    public void complete(OffsetDateTime now) {
        requireStatus(OrderStatus.COOKING);
        this.orderStatus = OrderStatus.COMPLETED;
        this.completedAt = now;
    }

    /** 탈퇴한 손님의 주소·연락처와 직접 적은 내용을 지운다. */
    public void eraseCustomerInput() {
        this.receiverPhone = null;
        this.deliveryAddress = null;
        this.deliveryAddressDetail = null;
        this.requestMemo = null;
        this.cancelReasonMemo = null;
    }

    /** 사장님에게 보이는 주문인지 확인한다. 결제되지 않았거나 시스템이 취소한 주문은 보이지 않는다. */
    public boolean isVisibleToOwner() {
        return orderStatus != OrderStatus.PAYMENT_PENDING && orderStatus != OrderStatus.FAILED
                && canceledBy != CanceledBy.SYSTEM;
    }

    /** 가게가 아직 처리 중인(배달지 전체를 봐야 하는) 주문인지 확인한다. */
    public boolean isInProgress() {
        return orderStatus == OrderStatus.PAID || orderStatus == OrderStatus.COOKING;
    }

    /** 화면 상태 문구. 같은 CANCELED라도 가게가 거절했으면 "거절됨"이다. */
    public String getStatusLabel() {
        return statusLabel(orderStatus, canceledBy);
    }

    /** {@link #getStatusLabel()}과 같은 규칙. Entity 없이 조회한 목록에 쓴다. */
    public static String statusLabel(OrderStatus status, CanceledBy canceledBy) {
        return canceledBy == CanceledBy.OWNER ? "거절됨" : status.getLabel();
    }

    /** 조리 완료 또는 취소 일시. 진행 중이면 null. */
    public OffsetDateTime getFinishedAt() {
        return completedAt != null ? completedAt : canceledAt;
    }

    private void requireStatus(OrderStatus required) {
        if (orderStatus != required) {
            throw new BusinessException(ErrorCode.ORDER_ALREADY_CHANGED);
        }
    }
}
