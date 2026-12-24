package com.delivery.user.repository;

import com.delivery.user.entity.SocialAccountEntity;
import com.delivery.user.entity.SocialProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 간편 로그인 연결 저장·조회.
 */
public interface SocialAccountRepository extends JpaRepository<SocialAccountEntity, Long> {

    Optional<SocialAccountEntity> findByProviderAndProviderUserId(SocialProvider provider, String providerUserId);

    /** 회원이 가입한 간편 로그인. */
    Optional<SocialAccountEntity> findFirstByUserIdOrderBySocialAccountId(Long userId);

    void deleteByUserId(Long userId);
}
