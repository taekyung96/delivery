package com.delivery.auth.repository;

import com.delivery.auth.entity.LoginType;
import com.delivery.auth.entity.UserLoginHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 로그인 시도 이력 저장·조회.
 */
public interface UserLoginHistoryRepository extends JpaRepository<UserLoginHistoryEntity, Long> {

    /** 이메일 로그인 잠금 계산(D1)에 쓸 최근 시도 — 최신순 최대 10건. */
    List<UserLoginHistoryEntity> findTop10ByUserEmailHashAndLoginTypeOrderByCreatedAtDesc(
            String userEmailHash, LoginType loginType);
}
