package com.delivery.mail.mapper;

import com.delivery.mail.vo.MailHistoryCountsVo;
import com.delivery.mail.vo.MailHistoryRowVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 운영자 메일 발송 이력 조회. 조회 전용.
 */
@Mapper
public interface MailAdminMapper {

    /**
     * 최근 발송순 이력.
     *
     * @param success   결과 필터, 전체면 null
     * @param emailHash 이메일 정확 검색용 해시, 없으면 null
     * @param nameLike  이름 부분 검색 패턴, 없으면 null
     * @param since     이 시각 이후만, 전체 기간이면 null
     */
    List<MailHistoryRowVo> findHistories(@Param("success") Boolean success, @Param("emailHash") String emailHash,
                                          @Param("nameLike") String nameLike, @Param("since") OffsetDateTime since,
                                          @Param("offset") long offset, @Param("limit") int limit);

    /** 결과별 건수. */
    MailHistoryCountsVo countHistories(@Param("emailHash") String emailHash, @Param("nameLike") String nameLike,
                                        @Param("since") OffsetDateTime since);
}
