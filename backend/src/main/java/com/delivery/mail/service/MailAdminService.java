package com.delivery.mail.service;

import com.delivery.mail.vo.MailHistoryListResponseVo;
import com.delivery.mail.vo.MailPreviewRequestVo;
import com.delivery.mail.vo.MailPreviewResponseVo;
import com.delivery.mail.vo.MailTemplateDetailResponseVo;
import com.delivery.mail.vo.MailTemplateSummaryResponseVo;
import com.delivery.mail.vo.MailTemplateUpdateRequestVo;
import com.delivery.mail.vo.MailTestSendResponseVo;

import java.util.List;

/**
 * 운영자의 메일 템플릿 수정·미리보기·테스트 발송·발송 이력 조회.
 */
public interface MailAdminService {

    List<MailTemplateSummaryResponseVo> listTemplates();

    MailTemplateDetailResponseVo getTemplate(String templateCode);

    /** 본문을 정화해 저장한다. 버전이 다르면 MAIL_TEMPLATE_CHANGED. */
    MailTemplateDetailResponseVo updateTemplate(String templateCode, MailTemplateUpdateRequestVo request);

    /** 저장하지 않은 내용을 예시 값으로 채워 돌려준다. */
    MailPreviewResponseVo preview(String templateCode, MailPreviewRequestVo request);

    /** 저장하지 않은 내용을 로그인한 운영자 본인 주소로 보낸다. */
    MailTestSendResponseVo testSend(String templateCode, MailPreviewRequestVo request, Long adminUserId);

    /**
     * 발송 이력.
     *
     * @param result SUCCESS·FAIL, 없으면 전체
     * @param q      '@'가 있으면 이메일 정확 검색, 아니면 이름 부분 검색
     * @param days   7·30·90, 없으면 전체 기간
     */
    MailHistoryListResponseVo listHistories(String result, String q, Integer days, int page);
}
