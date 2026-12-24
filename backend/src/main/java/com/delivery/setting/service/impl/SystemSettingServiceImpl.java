package com.delivery.setting.service.impl;

import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.setting.entity.SystemSettingEntity;
import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.repository.SystemSettingRepository;
import com.delivery.setting.service.SystemSettingChangeEvent;
import com.delivery.setting.service.SystemSettingService;
import com.delivery.setting.vo.SystemSettingResponseVo;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.UserSummaryVo;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SystemSettingServiceImpl implements SystemSettingService {

    private final SystemSettingRepository settingRepository;
    private final AdminAuditService adminAuditService;
    private final UserService userService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public int getInt(SystemSettingKey key) {
        return settingRepository.findById(key.name())
                .map(setting -> Integer.parseInt(setting.getSettingValue()))
                .orElseThrow(() -> new IllegalStateException("설정 행이 없어요: " + key));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOn(SystemSettingKey key) {
        return settingRepository.findById(key.name())
                .map(setting -> "Y".equals(setting.getSettingValue()))
                .orElseThrow(() -> new IllegalStateException("설정 행이 없어요: " + key));
    }

    @Override
    @Transactional(readOnly = true)
    public SystemSettingResponseVo get(SystemSettingKey key) {
        return settingRepository.findById(key.name()).map(this::toResponse)
                .orElseThrow(() -> new IllegalStateException("설정 행이 없어요: " + key));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SystemSettingResponseVo> list() {
        return settingRepository.findAll(Sort.by("settingKey")).stream()
                .filter(setting -> SystemSettingKey.valueOf(setting.getSettingKey()).isOnSettingScreen())
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public SystemSettingResponseVo change(SystemSettingKey key, String value, Long adminUserId) {
        String next = key.normalize(value);
        SystemSettingEntity setting = settingRepository.findForUpdate(key.name())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        String before = setting.getSettingValue();
        if (!before.equals(next)) {
            eventPublisher.publishEvent(new SystemSettingChangeEvent(key, next, adminUserId));
            setting.change(next, adminUserId);
            settingRepository.flush();
            adminAuditService.record(AuditAction.SETTING_CHANGE, setting.getSettingName(), before + " → " + next);
        }
        return toResponse(setting);
    }

    private SystemSettingResponseVo toResponse(SystemSettingEntity setting) {
        Long updatedBy = setting.getUpdatedByUserId();
        String name = updatedBy == null ? null
                : userService.findSummary(updatedBy).map(UserSummaryVo::userName).orElse(null);
        return new SystemSettingResponseVo(setting.getSettingKey(), setting.getSettingName(),
                setting.getSettingDescription(), setting.getSettingValue(),
                updatedBy == null ? null : setting.getUpdatedAt(), name);
    }
}
