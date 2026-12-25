package com.delivery.audit.service.impl;

import com.delivery.audit.entity.OwnerDownloadLogEntity;
import com.delivery.audit.entity.OwnerDownloadType;
import com.delivery.audit.repository.OwnerDownloadLogRepository;
import com.delivery.audit.service.OwnerDownloadLogService;
import com.delivery.auth.vo.LoginClientInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class OwnerDownloadLogServiceImpl implements OwnerDownloadLogService {

    private final OwnerDownloadLogRepository downloadLogRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void record(Long ownerUserId, OwnerDownloadType type, String condition, int rowCount) {
        downloadLogRepository.save(OwnerDownloadLogEntity.builder()
                .ownerUserId(ownerUserId)
                .downloadType(type)
                .downloadCondition(condition)
                .rowCount(rowCount)
                .clientIp(LoginClientInfo.current().clientIp())
                .createdAt(OffsetDateTime.now(clock))
                .build());
    }

    @Override
    @Transactional
    public void deleteBefore(OffsetDateTime before) {
        downloadLogRepository.deleteBefore(before);
    }
}
