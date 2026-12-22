package com.delivery.adminrole.mapper;

import com.delivery.adminrole.vo.AdminAccessRowVo;
import com.delivery.adminrole.vo.AdminScope;
import com.delivery.adminrole.vo.AdminStaffRowVo;
import com.delivery.user.vo.OwnerStatusCountsVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 운영자 권한·운영자 목록 조회. 조회 전용. */
@Mapper
public interface AdminRoleMapper {

    /** 이용 중인 운영자의 권한. 메뉴 1개당 1행, 메뉴가 없으면 menuCode가 null인 1행. */
    List<AdminAccessRowVo> findAccess(@Param("userId") Long userId);

    List<AdminStaffRowVo> findStaff(@Param("scope") AdminScope scope, @Param("me") Long me,
            @Param("status") String status, @Param("roleId") Long roleId, @Param("nameLike") String nameLike,
            @Param("offset") long offset, @Param("limit") int limit);

    OwnerStatusCountsVo countStaff(@Param("scope") AdminScope scope, @Param("roleId") Long roleId,
            @Param("nameLike") String nameLike);

    /** 볼 수 없거나 운영자가 아니면 null. */
    AdminStaffRowVo findStaffById(@Param("scope") AdminScope scope, @Param("userId") Long userId);

    long countByRole(@Param("roleId") Long roleId);
}
