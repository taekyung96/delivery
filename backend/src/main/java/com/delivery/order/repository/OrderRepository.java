package com.delivery.order.repository;

import com.delivery.order.entity.OrderEntity;
import com.delivery.order.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 주문 저장·조회. 사장님 조회는 가게 ID로, 손님 조회는 회원 ID로 범위를 제한한다.
 */
public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    Optional<OrderEntity> findByOrderNoAndUserId(String orderNo, Long userId);

    /** 결제 처리용. 같은 주문의 승인·만료가 겹치지 않게 주문 행을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OrderEntity> findWithLockByOrderNoAndUserId(String orderNo, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OrderEntity> findWithLockByOrderId(Long orderId);

    /** 가게의 특정 상태 주문을 메뉴와 함께 조회한다. */
    @Query("select o from OrderEntity o left join fetch o.items where o.storeId = :storeId and o.orderStatus = :status")
    List<OrderEntity> findByStatusWithItems(@Param("storeId") Long storeId, @Param("status") OrderStatus status,
            Sort sort);

    /**
     * 기간 안에 끝난(조리 완료·손님 취소·가게 거절) 주문 ID를 최근 것부터 조회한다.
     * 건수 제한과 컬렉션 fetch join을 함께 쓰지 않으려고 ID만 먼저 가져온다.
     */
    @Query("""
            select o.orderId from OrderEntity o
            where o.storeId = :storeId
              and ((o.orderStatus = com.delivery.order.entity.OrderStatus.COMPLETED
                      and o.completedAt >= :from and o.completedAt < :to)
                or (o.orderStatus = com.delivery.order.entity.OrderStatus.CANCELED
                      and o.canceledBy <> com.delivery.order.entity.CanceledBy.SYSTEM
                      and o.canceledAt >= :from and o.canceledAt < :to))
            order by coalesce(o.completedAt, o.canceledAt) desc, o.orderId desc
            """)
    List<Long> findFinishedIds(@Param("storeId") Long storeId, @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to, Limit limit);

    /** {@link #findFinishedIds}로 고른 주문을 메뉴와 함께 같은 순서로 조회한다. */
    @Query("""
            select o from OrderEntity o left join fetch o.items
            where o.orderId in :orderIds
            order by coalesce(o.completedAt, o.canceledAt) desc, o.orderId desc
            """)
    List<OrderEntity> findFinishedWithItems(@Param("orderIds") List<Long> orderIds);

    @Query("select o from OrderEntity o left join fetch o.items where o.orderId = :orderId and o.storeId = :storeId")
    Optional<OrderEntity> findByOrderIdAndStoreIdWithItems(@Param("orderId") Long orderId,
            @Param("storeId") Long storeId);

    /** 가게에서 가장 최근에 수락한 주문. */
    Optional<OrderEntity> findFirstByStoreIdAndAcceptedAtIsNotNullOrderByAcceptedAtDesc(Long storeId);

    /** 가게에 결제까지 끝난 주문이 한 건이라도 있는지 확인한다. */
    boolean existsByStoreIdAndPaidAtIsNotNull(Long storeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<OrderEntity> findWithLockByUserId(Long userId);

    /** 탈퇴한 회원의 주문 가운데 배송지가 남은 것. */
    @Query("""
            select o from OrderEntity o
            where o.receiverPhone is not null
              and exists (select 1 from UserEntity u
                          where u.userId = o.userId
                            and u.userStatus = com.delivery.user.entity.UserStatus.WITHDRAWN)
            """)
    List<OrderEntity> findWithdrawnWithDeliveryInfo();

    /** 탈퇴한 회원이 기준 일시보다 먼저 만든 주문 ID. */
    @Query("""
            select o.orderId from OrderEntity o
            where o.createdAt < :before
              and exists (select 1 from UserEntity u
                          where u.userId = o.userId
                            and u.userStatus = com.delivery.user.entity.UserStatus.WITHDRAWN)
            """)
    List<Long> findWithdrawnIdsBefore(@Param("before") OffsetDateTime before, Limit limit);

    @Modifying
    @Query("""
            delete from OrderItemOptionEntity x where x.orderItem.orderItemId in
                (select i.orderItemId from OrderItemEntity i where i.order.orderId in :orderIds)
            """)
    void deleteItemOptions(@Param("orderIds") List<Long> orderIds);

    @Modifying
    @Query("delete from OrderItemEntity i where i.order.orderId in :orderIds")
    void deleteItems(@Param("orderIds") List<Long> orderIds);

    @Modifying
    @Query("delete from OrderEntity o where o.orderId in :orderIds")
    void deleteOrders(@Param("orderIds") List<Long> orderIds);
}
