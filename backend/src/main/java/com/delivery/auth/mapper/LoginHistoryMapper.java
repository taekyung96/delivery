package com.delivery.auth.mapper;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.auth.vo.LoginHistoryCountsVo;
import com.delivery.auth.vo.LoginHistoryRowVo;
import com.delivery.global.util.DatePeriod;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 운영자 로그인 이력 조회. 조회 전용.
 */
@Mapper
public interface LoginHistoryMapper {

    /** 최근 시도순. 조건이 null이면 걸지 않는다. */
    List<LoginHistoryRowVo> findHistories(@Param("scope") AdminScope scope, @Param("success") Boolean success, @Param("emailHash") String emailHash,
            @Param("nameLike") String nameLike, @Param("period") DatePeriod period, @Param("offset") long offset,
            @Param("limit") int limit);

    LoginHistoryCountsVo countHistories(@Param("scope") AdminScope scope, @Param("emailHash") String emailHash, @Param("nameLike") String nameLike,
            @Param("period") DatePeriod period);
}
