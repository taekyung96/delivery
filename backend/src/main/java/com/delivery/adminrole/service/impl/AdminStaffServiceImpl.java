package com.delivery.adminrole.service.impl;

import com.delivery.adminrole.mapper.AdminRoleMapper;
import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.adminrole.service.AdminStaffService;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.vo.AdminStaffRegisterRequestVo;
import com.delivery.adminrole.vo.AdminStaffResponseVo;
import com.delivery.adminrole.vo.AdminStaffRowVo;
import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.MaskingUtils;
import com.delivery.global.util.SqlUtils;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.AdminAccountVo;
import com.delivery.user.vo.OwnerContactVo;
import com.delivery.user.vo.OwnerStatus;
import com.delivery.user.vo.OwnerStatusCountsVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 운영자 계정 관리 구현. 자기 계정은 바꿀 수 없고, 바꾸는 사람은 잠금 뒤에도 이용 중이어야 해서
 * 이용 중인 마스터가 항상 한 명 이상 남는다 (M5).
 */
@Service
@RequiredArgsConstructor
public class AdminStaffServiceImpl implements AdminStaffService {

    private final AdminRoleMapper roleMapper;
    private final AdminRoleService roleService;
    private final UserService userService;
    private final AdminAuditService adminAuditService;
    private final CryptoProperties cryptoProperties;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PageResponseVo<AdminStaffResponseVo, OwnerStatusCountsVo> list(AdminAccess me, String status,
            Long roleId, String q, int page) {
        OwnerStatus parsed = parseStatus(status);
        String keyword = q == null ? "" : q.trim();
        String nameLike = keyword.isEmpty() ? null : SqlUtils.containsPattern(keyword);
        OwnerStatusCountsVo counts = roleMapper.countStaff(me.scope(), roleId, nameLike);
        long total = parsed == null ? counts.all() : switch (parsed) {
            case ACTIVE -> counts.active();
            case PENDING -> counts.pending();
            case SUSPENDED -> counts.suspended();
        };
        int safePage = Math.max(page, 0);
        List<AdminStaffResponseVo> items = roleMapper
                .findStaff(me.scope(), me.userId(), parsed == null ? null : parsed.name(), roleId, nameLike,
                        (long) safePage * PageResponseVo.PAGE_SIZE, PageResponseVo.PAGE_SIZE)
                .stream()
                .map(row -> toResponse(me, row))
                .toList();
        return PageResponseVo.of(items, safePage, total, counts);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminStaffResponseVo get(AdminAccess me, Long userId) {
        AdminStaffRowVo row = roleMapper.findStaffById(me.scope(), userId);
        if (row == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return toResponse(me, row);
    }

    @Override
    @Transactional
    public OwnerContactVo register(Long adminUserId, AdminStaffRegisterRequestVo request) {
        AdminAccess actor = roleService.lockAndRequire(adminUserId, AdminMenu.STAFF);
        roleService.requireAssignable(actor, request.roleId());
        String email = request.email().trim();
        Long userId = userService.createInvitedAdmin(email, request.userName().strip(), request.roleId());
        record(AuditAction.ADMIN_REGISTER, request.userName().strip(), roleService.roleName(request.roleId()),
                userId);
        return new OwnerContactVo(userId, email, request.userName().strip());
    }

    @Override
    @Transactional
    public void changeRole(Long adminUserId, Long targetUserId, Long roleId) {
        AdminAccess actor = roleService.lockAndRequire(adminUserId, AdminMenu.STAFF);
        AdminAccountVo target = requireTarget(actor, targetUserId);
        if (target.roleId().equals(roleId)) {
            return;
        }
        roleService.requireAssignable(actor, roleId);
        String before = roleService.roleName(target.roleId());
        userService.changeAdminRole(targetUserId, roleId);
        record(AuditAction.ADMIN_ROLE_CHANGE, target.userName(), before + " → " + roleService.roleName(roleId),
                targetUserId);
    }

    @Override
    @Transactional
    public void suspend(Long adminUserId, Long targetUserId) {
        requireTarget(roleService.lockAndRequire(adminUserId, AdminMenu.STAFF), targetUserId);
        userService.suspend(adminUserId, targetUserId, OffsetDateTime.now(clock), UserRole.ADMIN);
    }

    @Override
    @Transactional
    public void activate(Long adminUserId, Long targetUserId) {
        requireTarget(roleService.lockAndRequire(adminUserId, AdminMenu.STAFF), targetUserId);
        userService.activate(targetUserId, UserRole.ADMIN);
    }

    @Override
    @Transactional
    public OwnerContactVo prepareSetupLink(Long adminUserId, Long targetUserId) {
        AdminAccountVo target = requireTarget(roleService.lockAndRequire(adminUserId, AdminMenu.STAFF),
                targetUserId);
        if (!target.active()) {
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }
        record(AuditAction.OWNER_SETUP_LINK_RESEND, target.userName(), "비밀번호 설정 메일", targetUserId);
        return new OwnerContactVo(target.userId(), target.email(), target.userName());
    }

    /** 바꿀 대상. 볼 수 없거나 운영자가 아니면 NOT_FOUND, 자기 자신이거나 같은 레벨 이상이면 FORBIDDEN. */
    private AdminAccountVo requireTarget(AdminAccess actor, Long targetUserId) {
        AdminAccountVo target = userService.findAdmin(targetUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (actor.userId().equals(targetUserId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "내 계정은 바꿀 수 없어요");
        }
        roleService.requireManageable(actor, target.roleId());
        return target;
    }

    private void record(AuditAction action, String userName, String detail, Long targetUserId) {
        adminAuditService.record(action, userName + " 운영자", detail, targetUserId);
    }

    private AdminStaffResponseVo toResponse(AdminAccess me, AdminStaffRowVo row) {
        boolean self = me.userId().equals(row.userId());
        String email = CryptoUtils.decrypt(row.userEmailEnc(), cryptoProperties.encryptSecretKey());
        return new AdminStaffResponseVo(row.userId(), row.userName(), MaskingUtils.maskEmail(email), row.roleId(),
                row.roleName(), OwnerStatus.of(row.userStatus(), row.hasPassword()), row.otpConnected(),
                row.lastLoginAt(), self, !self && me.scope().canManage(row.roleLevel()));
    }

    private static OwnerStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return Arrays.stream(OwnerStatus.values())
                .filter(value -> value.name().equals(status))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "상태 값이 올바르지 않아요"));
    }
}
