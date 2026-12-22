package com.delivery.adminrole.service;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.vo.AdminMenuGroupResponseVo;
import com.delivery.adminrole.vo.AdminMenuOrderRequestVo;
import com.delivery.adminrole.vo.AdminMenuUpdateRequestVo;
import com.delivery.adminrole.vo.AdminMyMenuResponseVo;
import com.delivery.adminrole.vo.AdminRoleListResponseVo;
import com.delivery.adminrole.vo.AdminRoleSaveRequestVo;

import java.util.List;
import java.util.Optional;

/** 운영자 권한과 메뉴. */
public interface AdminRoleService {

    /** 이용 중인 운영자가 아니면 empty. */
    Optional<AdminAccess> findAccess(Long userId);

    Long masterRoleId();

    /**
     * 바꾸는 트랜잭션 안에서 잠금을 잡은 뒤 내 권한을 다시 읽는다. 메뉴를 못 쓰게 됐으면 거절한다.
     */
    AdminAccess lockAndRequire(Long userId, AdminMenu menu);

    /** 잠근 뒤에 부른다. 볼 수 없으면 NOT_FOUND, 내 레벨 이상이거나 내가 못 쓰는 메뉴가 있으면 FORBIDDEN. */
    void requireAssignable(AdminAccess actor, Long roleId);

    /** 잠근 뒤에 부른다. 지금 권한을 볼 수 없으면 NOT_FOUND, 바꿀 수 없는 레벨이면 FORBIDDEN. */
    void requireManageable(AdminAccess actor, Long roleId);

    String roleName(Long roleId);

    AdminRoleListResponseVo listRoles(AdminAccess me);

    Long createRole(Long adminUserId, AdminRoleSaveRequestVo request);

    void updateRole(Long adminUserId, Long roleId, AdminRoleSaveRequestVo request);

    void deleteRole(Long adminUserId, Long roleId);

    AdminMyMenuResponseVo myMenus(AdminAccess me);

    List<AdminMenuGroupResponseVo> listMenus();

    void renameGroup(Long adminUserId, String groupCode, String name);

    void updateMenu(Long adminUserId, AdminMenu menuCode, AdminMenuUpdateRequestVo request);

    void reorderMenus(Long adminUserId, AdminMenuOrderRequestVo request);
}
