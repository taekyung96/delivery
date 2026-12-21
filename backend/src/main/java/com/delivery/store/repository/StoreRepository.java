package com.delivery.store.repository;

import com.delivery.store.entity.StoreEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 가게 저장·조회.
 */
public interface StoreRepository extends JpaRepository<StoreEntity, Long> {

    Optional<StoreEntity> findByOwnerUserId(Long ownerUserId);
}
