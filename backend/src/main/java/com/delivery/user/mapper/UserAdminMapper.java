package com.delivery.user.mapper;

import com.delivery.user.vo.OwnerListRowVo;
import com.delivery.user.vo.OwnerMailTargetRowVo;
import com.delivery.user.vo.OwnerStatusCountsVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 운영자 사장님 목록 조회 (D5) — 조건이 바뀌는 목록 조회라 MyBatis를 쓴다. 조회 전용, 쓰기는 JPA만 쓴다.
 */
@Mapper
public interface UserAdminMapper {

    /**
     * 사장님 목록을 최신 등록순으로 조회한다. 이메일은 암호문 그대로 돌려주고(복호화·가림은 서비스가 한다).
     *
     * @param status    "ACTIVE" | "PENDING" | "SUSPENDED" 중 하나, 전체면 null
     * @param emailHash 이메일 정확 검색용 해시, 없으면 null
     * @param nameLike  이름 부분 검색 패턴(%already escaped%), 없으면 null
     */
    List<OwnerListRowVo> findOwners(@Param("status") String status, @Param("emailHash") String emailHash,
                                     @Param("nameLike") String nameLike, @Param("offset") long offset,
                                     @Param("limit") int limit);

    /** 상태별 사장님 수 — 검색어(emailHash·nameLike)만 반영하고 status 필터는 없다 (D6). */
    OwnerStatusCountsVo countByStatus(@Param("emailHash") String emailHash, @Param("nameLike") String nameLike);

    /** 정지되지 않은 사장님과 가게 이름. */
    List<OwnerMailTargetRowVo> findMailTargets(@Param("filter") String filter);

    /** 주어진 이메일 해시 가운데 정지 계정의 것. */
    List<String> findSuspendedEmailHashes(@Param("hashes") Collection<String> hashes);
}
