package com.delivery.mail.mapper;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.mail.vo.MailCampaignCountsVo;
import com.delivery.mail.vo.MailCampaignListRowVo;
import com.delivery.mail.vo.MailHistoryCountsVo;
import com.delivery.mail.vo.MailRecipientCountsVo;
import com.delivery.mail.vo.MailRecipientRowVo;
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
    List<MailHistoryRowVo> findHistories(@Param("scope") AdminScope scope, @Param("success") Boolean success, @Param("emailHash") String emailHash,
                                          @Param("nameLike") String nameLike, @Param("since") OffsetDateTime since,
                                          @Param("offset") long offset, @Param("limit") int limit);

    /** 결과별 건수. */
    MailHistoryCountsVo countHistories(@Param("scope") AdminScope scope, @Param("emailHash") String emailHash, @Param("nameLike") String nameLike,
                                        @Param("since") OffsetDateTime since);

    /** 최근에 만든 순. 상태 필터가 null이면 전체. */
    List<MailCampaignListRowVo> findCampaigns(@Param("status") String status, @Param("nameLike") String nameLike,
                                               @Param("offset") long offset, @Param("limit") int limit);

    MailCampaignCountsVo countCampaigns(@Param("nameLike") String nameLike);

    /**
     * 캠페인의 받는 사람. 제외된 줄이 먼저, 그다음 줄 번호 순.
     *
     * @param status 상태 필터, 전체면 null
     */
    List<MailRecipientRowVo> findRecipients(@Param("campaignId") Long campaignId, @Param("status") String status,
                                             @Param("emailHash") String emailHash, @Param("nameLike") String nameLike,
                                             @Param("offset") long offset, @Param("limit") int limit);

    long countRecipients(@Param("campaignId") Long campaignId, @Param("status") String status,
                          @Param("emailHash") String emailHash, @Param("nameLike") String nameLike);

    MailRecipientCountsVo countRecipientsByStatus(@Param("campaignId") Long campaignId);
}
