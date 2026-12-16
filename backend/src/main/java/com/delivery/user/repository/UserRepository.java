package com.delivery.user.repository;

import com.delivery.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 회원 저장·조회.
 */
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUserEmailHash(String userEmailHash);

    boolean existsByUserEmailHash(String userEmailHash);
}
