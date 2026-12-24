package com.delivery.store.repository;

import com.delivery.store.entity.StoreEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 가게 저장·조회.
 */
public interface StoreRepository extends JpaRepository<StoreEntity, Long> {

    Optional<StoreEntity> findByOwnerUserId(Long ownerUserId);

    /** 손님에게 보이는 가게. 영업 중 먼저, 그다음 최근 등록순. */
    // shortcut: 한 번에 모두 읽는다. 가게가 수백 곳이 되면 페이지로 나눈다
    @Query("""
            select distinct s from StoreEntity s left join fetch s.categoryCodes
            where s.use = true
              and exists (select 1 from UserEntity u
                          where u.userId = s.ownerUserId
                            and u.userStatus = com.delivery.user.entity.UserStatus.ACTIVE)
            order by s.open desc, s.storeId desc
            """)
    List<StoreEntity> findAllForCustomer();

    @Query("""
            select s from StoreEntity s
            where s.storeId = :storeId and s.use = true
              and exists (select 1 from UserEntity u
                          where u.userId = s.ownerUserId
                            and u.userStatus = com.delivery.user.entity.UserStatus.ACTIVE)
            """)
    Optional<StoreEntity> findForCustomer(@Param("storeId") Long storeId);

    /** 저장용 조회. 같은 가게를 동시에 저장하면 분류가 섞이지 않게 차례로 처리한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StoreEntity> findWithLockByOwnerUserId(Long ownerUserId);
}
