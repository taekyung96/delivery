package com.delivery.auth.repository;

import com.delivery.auth.entity.UserOtpEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface UserOtpRepository extends JpaRepository<UserOtpEntity, Long> {

    /** 잠글 행이 있도록 빈 행을 만든다. 이미 있으면 아무것도 하지 않는다. */
    @Transactional
    @Modifying
    @Query(value = "INSERT INTO tb_user_otp (user_id) VALUES (:userId) ON CONFLICT (user_id) DO NOTHING",
            nativeQuery = true)
    void insertIfAbsent(@Param("userId") Long userId);

    /**
     * 코드 확인·연결 전에 행을 잠가 읽는다. 다른 요청이 잠그고 있으면 기다리지 않고 바로 실패한다 — 기다리는
     * 요청들이 DB 커넥션을 쥐고 있으면, 잠근 요청이 실패 기록용 커넥션을 얻지 못한다.
     */
    @Query(value = "SELECT * FROM tb_user_otp WHERE user_id = :userId FOR UPDATE NOWAIT", nativeQuery = true)
    Optional<UserOtpEntity> findForUpdate(@Param("userId") Long userId);
}
