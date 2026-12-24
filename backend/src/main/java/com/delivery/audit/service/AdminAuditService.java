package com.delivery.audit.service;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.vo.AdminAuditCountsVo;
import com.delivery.audit.vo.AdminAuditItemResponseVo;
import com.delivery.global.response.PageResponseVo;

import java.time.LocalDate;

/**
 * 운영자 작업 기록. 기록은 바꾸는 작업의 트랜잭션에 함께 들어간다 — 기록이 실패하면 작업도 취소된다.
 */
public interface AdminAuditService {

    /** 로그인한 운영자와 현재 요청의 IP로 기록한다. 둘 중 하나라도 모르면 예외. */
    void record(AuditAction action, String targetName, String detail);

    /** 대상이 운영자인 작업. 대상을 볼 수 없는 운영자에게는 기록이 보이지 않는다. */
    void record(AuditAction action, String targetName, String detail, Long targetUserId);

    /** 로그인 전 단계처럼 운영자를 직접 아는 곳에서 기록한다. */
    void record(Long adminUserId, String clientIp, AuditAction action, String targetName, String detail);

    PageResponseVo<AdminAuditItemResponseVo, AdminAuditCountsVo> list(AdminScope scope, String type, String q,
            LocalDate from, LocalDate to, int page);
}
