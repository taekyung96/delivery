package com.delivery.auth.service.impl;

import com.delivery.auth.entity.UserOtpEntity;
import com.delivery.auth.repository.UserOtpRepository;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.service.SystemSettingChangeEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 2차 인증을 켜는 운영자는 자기 인증 앱이 연결돼 있어야 한다 (T3). */
@Component
@RequiredArgsConstructor
class AdminOtpSettingGuard {

    private final UserOtpRepository userOtpRepository;

    @EventListener
    void check(SystemSettingChangeEvent event) {
        if (event.key() == SystemSettingKey.ADMIN_OTP_ENABLED && "Y".equals(event.value())
                && !userOtpRepository.findById(event.adminUserId()).map(UserOtpEntity::isRegistered).orElse(false)) {
            throw new BusinessException(ErrorCode.OTP_NOT_REGISTERED);
        }
    }
}
