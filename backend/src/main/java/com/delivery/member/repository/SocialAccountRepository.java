package com.delivery.member.repository;

import com.delivery.member.entity.SocialAccountEntity;
import com.delivery.member.entity.SocialProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 간편 로그인 연결 저장·조회.
 */
public interface SocialAccountRepository extends JpaRepository<SocialAccountEntity, Long> {

    Optional<SocialAccountEntity> findByProviderAndProviderUserId(SocialProvider provider, String providerUserId);
}
