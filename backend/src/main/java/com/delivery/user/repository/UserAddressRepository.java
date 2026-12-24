package com.delivery.user.repository;

import com.delivery.user.entity.UserAddressEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 손님 배송지 저장·조회.
 */
public interface UserAddressRepository extends JpaRepository<UserAddressEntity, Long> {

    /** 기본 배송지, 최근 등록 순서. */
    List<UserAddressEntity> findByUserIdOrderByDefaultAddressDescUserAddressIdDesc(Long userId);

    Optional<UserAddressEntity> findByUserAddressIdAndUserId(Long userAddressId, Long userId);

    Optional<UserAddressEntity> findByUserIdAndDefaultAddressTrue(Long userId);

    Optional<UserAddressEntity> findFirstByUserIdOrderByUserAddressIdDesc(Long userId);

    int countByUserId(Long userId);

    void deleteByUserId(Long userId);
}
