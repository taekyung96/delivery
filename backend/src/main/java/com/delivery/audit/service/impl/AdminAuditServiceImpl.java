package com.delivery.audit.service.impl;

import java.time.LocalDate;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.List;
import java.util.Arrays;
import java.time.OffsetDateTime;
import java.time.Clock;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import com.delivery.user.entity.UserRole;
import com.delivery.global.util.SqlUtils;
import com.delivery.global.util.DatePeriod;
import com.delivery.global.util.MaskingUtils;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.exception.BusinessException;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.audit.vo.AdminAuditActionCountRowVo;
import com.delivery.audit.entity.AdminAuditLogEntity;
import com.delivery.adminrole.vo.AdminScope;
import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.mapper.AdminAuditMapper;
import com.delivery.audit.repository.AdminAuditLogRepository;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.audit.vo.AdminAuditCountsVo;
import com.delivery.audit.vo.AdminAuditItemResponseVo;
import com.delivery.global.response.PageResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminAuditServiceImpl implements AdminAuditService {

    private final AdminAuditLogRepository auditLogRepository;
    private final AdminAuditMapper auditMapper;
    private final Clock clock;

    @Override
    @Transactional
    public void record(AuditAction action, String targetName, String detail) {
        record(action, targetName, detail, (Long) null);
    }

    @Override
    @Transactional
    public void record(AuditAction action, String targetName, String detail, Long targetUserId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser admin)
                || admin.userRole() != UserRole.ADMIN
                || !(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            throw new IllegalStateException("작업한 운영자를 알 수 없어요: " + action);
        }
        save(admin.userId(), LoginClientInfo.from(attributes.getRequest()).clientIp(), action, targetName, detail,
                targetUserId);
    }

    @Override
    @Transactional
    public void record(Long adminUserId, String clientIp, AuditAction action, String targetName, String detail) {
        save(adminUserId, clientIp, action, targetName, detail, null);
    }

    private void save(Long adminUserId, String clientIp, AuditAction action, String targetName, String detail,
            Long targetUserId) {
        auditLogRepository.save(AdminAuditLogEntity.builder()
                .adminUserId(adminUserId)
                .auditAction(action)
                .targetName(targetName)
                .auditDetail(detail)
                .clientIp(clientIp)
                .targetUserId(targetUserId)
                .createdAt(OffsetDateTime.now(clock))
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseVo<AdminAuditItemResponseVo, AdminAuditCountsVo> list(AdminScope scope, String type, String q,
            LocalDate from, LocalDate to, int page) {
        AuditAction.Group group = parseGroup(type);
        DatePeriod period = DatePeriod.of(from, to);
        String keyword = q == null ? "" : q.trim();
        String nameLike = keyword.isEmpty() ? null : SqlUtils.containsPattern(keyword);

        Map<AuditAction.Group, Long> byGroup = auditMapper.countByAction(scope, nameLike, period).stream()
                .collect(Collectors.groupingBy(row -> row.action().getGroup(),
                        Collectors.summingLong(AdminAuditActionCountRowVo::total)));
        AdminAuditCountsVo counts = new AdminAuditCountsVo(
                byGroup.values().stream().mapToLong(Long::longValue).sum(),
                byGroup.getOrDefault(AuditAction.Group.ACCOUNT, 0L),
                byGroup.getOrDefault(AuditAction.Group.MAIL, 0L),
                byGroup.getOrDefault(AuditAction.Group.NOTICE, 0L),
                byGroup.getOrDefault(AuditAction.Group.ORDER, 0L),
                byGroup.getOrDefault(AuditAction.Group.SETTING, 0L));
        long totalCount = group == null ? counts.all() : byGroup.getOrDefault(group, 0L);
        List<AuditAction> actions = group == null ? null
                : Arrays.stream(AuditAction.values()).filter(action -> action.getGroup() == group).toList();
        int safePage = Math.max(page, 0);
        List<AdminAuditItemResponseVo> items = auditMapper
                .findAudits(scope, actions, nameLike, period, (long) safePage * PageResponseVo.PAGE_SIZE,
                        PageResponseVo.PAGE_SIZE)
                .stream()
                .map(row -> new AdminAuditItemResponseVo(row.auditLogId(), row.createdAt(), row.adminName(),
                        row.action(), row.action().getLabel(), row.targetName(), row.detail(),
                        MaskingUtils.maskIp(row.clientIp())))
                .toList();
        return PageResponseVo.of(items, safePage, totalCount, counts);
    }

    private static AuditAction.Group parseGroup(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        return Arrays.stream(AuditAction.Group.values())
                .filter(group -> group.name().equals(type))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "종류 값이 올바르지 않아요"));
    }
}
