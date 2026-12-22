package com.delivery.store.service.impl;

import com.delivery.store.entity.StoreEntity;
import com.delivery.store.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * 가게 생성 시도를 별도 트랜잭션(REQUIRES_NEW)으로 분리한다. 동시에 2번 저장하면 owner_user_id UK(D2)가
 * 두 번째 삽입을 막는데, PostgreSQL은 제약 위반이 난 트랜잭션에서 바로 이어서 다른 SQL을 실행할 수 없다
 * ("current transaction is aborted"). 그래서 실패해도 바깥 트랜잭션(이어지는 재조회·수정)이 영향받지 않도록
 * 이 시도만 별도 커넥션의 트랜잭션에서 실행하고, 실패하면 그 트랜잭션만 롤백된다.
 */
@Component
@RequiredArgsConstructor
class StoreCreateExecutor {

    private final StoreRepository storeRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public StoreEntity tryCreate(Long ownerUserId, String storeName, Set<String> categoryCodes,
                                  long minOrderAmount, long deliveryFee) {
        return storeRepository.saveAndFlush(
                StoreEntity.create(ownerUserId, storeName, categoryCodes, minOrderAmount, deliveryFee));
    }
}
