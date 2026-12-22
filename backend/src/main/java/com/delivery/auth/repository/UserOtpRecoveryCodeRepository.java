package com.delivery.auth.repository;

import com.delivery.auth.entity.UserOtpRecoveryCodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserOtpRecoveryCodeRepository extends JpaRepository<UserOtpRecoveryCodeEntity, Long> {

    Optional<UserOtpRecoveryCodeEntity> findByUserIdAndRecoveryCodeHashAndUsedFalse(Long userId,
                                                                                    String recoveryCodeHash);

    @Modifying(flushAutomatically = true)
    @Query("delete from UserOtpRecoveryCodeEntity c where c.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
