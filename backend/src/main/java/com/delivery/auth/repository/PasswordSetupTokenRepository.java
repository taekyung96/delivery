package com.delivery.auth.repository;

import com.delivery.auth.entity.PasswordSetupTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 비밀번호 설정 토큰 저장·조회. 발급·검증 로직은 Task 3에서 추가한다.
 */
public interface PasswordSetupTokenRepository extends JpaRepository<PasswordSetupTokenEntity, Long> {
}
