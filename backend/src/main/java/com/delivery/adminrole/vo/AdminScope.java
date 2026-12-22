package com.delivery.adminrole.vo;

/** 볼 수 있는 운영자의 범위 — 내 권한과 더 낮은 레벨 (마스터는 전부). */
public record AdminScope(Long roleId, int level, boolean master) {

    public boolean canSee(Long targetRoleId, int targetLevel) {
        return master || roleId.equals(targetRoleId) || targetLevel > level;
    }

    /** 등록·변경·정지·삭제할 수 있는 레벨인지. */
    public boolean canManage(int targetLevel) {
        return master || targetLevel > level;
    }
}
