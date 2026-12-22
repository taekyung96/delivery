package com.delivery.adminrole.service;

import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.vo.AdminStaffRegisterRequestVo;
import com.delivery.adminrole.vo.AdminStaffResponseVo;
import com.delivery.global.response.PageResponseVo;
import com.delivery.user.vo.OwnerContactVo;
import com.delivery.user.vo.OwnerStatusCountsVo;

/** 운영자 계정 관리. 바꾸는 메서드는 저장하는 트랜잭션 안에서 내 권한을 다시 확인한다. */
public interface AdminStaffService {

    PageResponseVo<AdminStaffResponseVo, OwnerStatusCountsVo> list(AdminAccess me, String status, Long roleId,
            String q, int page);

    AdminStaffResponseVo get(AdminAccess me, Long userId);

    OwnerContactVo register(Long adminUserId, AdminStaffRegisterRequestVo request);

    void changeRole(Long adminUserId, Long targetUserId, Long roleId);

    void suspend(Long adminUserId, Long targetUserId);

    void activate(Long adminUserId, Long targetUserId);

    /** 설정 링크를 다시 보낼 대상. 작업 기록을 함께 남긴다. */
    OwnerContactVo prepareSetupLink(Long adminUserId, Long targetUserId);
}
