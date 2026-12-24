package com.delivery.audit.mapper;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.vo.AdminAuditActionCountRowVo;
import com.delivery.audit.vo.AdminAuditRowVo;
import com.delivery.global.util.DatePeriod;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 운영자 작업 기록 조회. 조회 전용. */
@Mapper
public interface AdminAuditMapper {

    /** 최근순. actions가 null이면 전체, 비어 있으면 결과가 없다. */
    List<AdminAuditRowVo> findAudits(@Param("scope") AdminScope scope, @Param("actions") List<AuditAction> actions, @Param("nameLike") String nameLike,
            @Param("period") DatePeriod period, @Param("offset") long offset, @Param("limit") int limit);

    List<AdminAuditActionCountRowVo> countByAction(@Param("scope") AdminScope scope, @Param("nameLike") String nameLike,
            @Param("period") DatePeriod period);
}
