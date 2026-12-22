package com.delivery.setting.repository;

import com.delivery.setting.entity.SystemSettingEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface SystemSettingRepository extends JpaRepository<SystemSettingEntity, String> {

    /** 값을 바꾸기 전에 행을 잠가 읽는다(기록의 "이전 값"이 어긋나지 않게). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SystemSettingEntity s WHERE s.settingKey = :key")
    Optional<SystemSettingEntity> findForUpdate(String key);
}
