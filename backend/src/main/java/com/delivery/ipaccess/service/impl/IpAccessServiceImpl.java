package com.delivery.ipaccess.service.impl;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.IpUtils;
import com.delivery.global.util.MaskingUtils;
import com.delivery.ipaccess.entity.AdminAllowedIpEntity;
import com.delivery.ipaccess.mapper.IpAccessMapper;
import com.delivery.ipaccess.repository.AdminAllowedIpRepository;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.ipaccess.vo.IpAccessCreateRequestVo;
import com.delivery.ipaccess.vo.IpAccessResponseVo;
import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.service.SystemSettingService;
import com.delivery.setting.vo.SystemSettingResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 접속 IP 제한 구현. 바꾸는 작업은 권한 잠금(lockAndRequire)으로 한 번에 하나씩 처리한다 — 켜기와 삭제가 겹쳐
 * 켠 사람의 IP가 빠지는 일을 막는다.
 */
@Service
@RequiredArgsConstructor
public class IpAccessServiceImpl implements IpAccessService {

    private final AdminAllowedIpRepository allowedIpRepository;
    private final IpAccessMapper ipAccessMapper;
    private final SystemSettingService systemSettingService;
    private final AdminRoleService adminRoleService;
    private final AdminAuditService adminAuditService;

    @Override
    @Transactional(readOnly = true)
    public void requireAllowed(String clientIp) {
        if (systemSettingService.isOn(SystemSettingKey.ADMIN_IP_RESTRICTED) && !isListed(clientIp)) {
            throw new BusinessException(ErrorCode.IP_NOT_ALLOWED, Map.of("clientIp", clientIp));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public IpAccessResponseVo get(String clientIp) {
        SystemSettingResponseVo setting = systemSettingService.get(SystemSettingKey.ADMIN_IP_RESTRICTED);
        List<IpAccessResponseVo.Item> items = ipAccessMapper.findAll().stream()
                .map(row -> new IpAccessResponseVo.Item(row.allowedIpId(), row.ip(), row.memo(), row.addedByName(),
                        row.addedAt(), IpUtils.contains(row.ip(), clientIp)))
                .toList();
        return new IpAccessResponseVo("Y".equals(setting.settingValue()), setting.updatedAt(),
                setting.updatedByName(), clientIp, items.stream().anyMatch(IpAccessResponseVo.Item::mine), items);
    }

    @Override
    @Transactional
    public void add(Long adminUserId, IpAccessCreateRequestVo request) {
        adminRoleService.lockAndRequire(adminUserId, AdminMenu.IP_ACCESS);
        String ip = IpUtils.normalizeRange(request.ip()).orElseThrow(() -> new BusinessException(
                ErrorCode.INVALID_INPUT, "IP 주소를 확인해 주세요. 대역은 /16부터 /32까지 쓸 수 있어요"));
        if (allowedIpRepository.existsByAllowedIp(ip)) {
            throw new BusinessException(ErrorCode.IP_DUPLICATED);
        }
        String memo = request.memo().strip();
        allowedIpRepository.save(AdminAllowedIpEntity.create(ip, memo, adminUserId));
        adminAuditService.record(AuditAction.IP_ADD, memo, MaskingUtils.maskIp(ip));
    }

    @Override
    @Transactional
    public void delete(Long adminUserId, Long allowedIpId, String clientIp) {
        adminRoleService.lockAndRequire(adminUserId, AdminMenu.IP_ACCESS);
        AdminAllowedIpEntity allowedIp = allowedIpRepository.findById(allowedIpId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (systemSettingService.isOn(SystemSettingKey.ADMIN_IP_RESTRICTED)
                && IpUtils.contains(allowedIp.getAllowedIp(), clientIp)) {
            throw new BusinessException(ErrorCode.IP_IN_USE);
        }
        allowedIpRepository.delete(allowedIp);
        adminAuditService.record(AuditAction.IP_DELETE, allowedIp.getAllowedIpMemo(),
                MaskingUtils.maskIp(allowedIp.getAllowedIp()));
    }

    @Override
    @Transactional
    public void changeEnabled(Long adminUserId, boolean enabled, String clientIp) {
        adminRoleService.lockAndRequire(adminUserId, AdminMenu.IP_ACCESS);
        if (enabled && !isListed(clientIp)) {
            throw new BusinessException(ErrorCode.IP_NOT_LISTED);
        }
        systemSettingService.change(SystemSettingKey.ADMIN_IP_RESTRICTED, enabled ? "Y" : "N", adminUserId);
    }

    private boolean isListed(String clientIp) {
        return allowedIpRepository.findAllIps().stream().anyMatch(ip -> IpUtils.contains(ip, clientIp));
    }
}
