package com.delivery.store.repository;

import com.delivery.store.entity.StoreEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

/**
 * 가게 저장·조회.
 */
public interface StoreRepository extends JpaRepository<StoreEntity, Long> {

    Optional<StoreEntity> findByOwnerUserId(Long ownerUserId);

    /** 저장용 조회. 같은 가게를 동시에 저장하면 분류가 섞이지 않게 차례로 처리한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StoreEntity> findWithLockByOwnerUserId(Long ownerUserId);
}
