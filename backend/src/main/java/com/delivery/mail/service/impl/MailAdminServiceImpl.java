package com.delivery.mail.service.impl;

import com.delivery.global.config.ClockConfig;
import com.delivery.global.config.FrontendProperties;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.MaskingUtils;
import com.delivery.global.util.SqlUtils;
import com.delivery.mail.AppMailProperties;
import com.delivery.mail.entity.MailTemplateEntity;
import com.delivery.mail.mapper.MailAdminMapper;
import com.delivery.mail.repository.MailTemplateRepository;
import com.delivery.mail.service.MailAdminService;
import com.delivery.mail.service.MailService;
import com.delivery.mail.vo.MailHistoryCountsVo;
import com.delivery.mail.vo.MailHistoryItemResponseVo;
import com.delivery.mail.vo.MailHistoryListResponseVo;
import com.delivery.mail.vo.MailHistoryRowVo;
import com.delivery.mail.vo.MailPreviewRequestVo;
import com.delivery.mail.vo.MailPreviewResponseVo;
import com.delivery.mail.vo.MailTemplateDetailResponseVo;
import com.delivery.mail.vo.MailTemplateSummaryResponseVo;
import com.delivery.mail.vo.MailTemplateUpdateRequestVo;
import com.delivery.mail.vo.MailTestSendResponseVo;
import com.delivery.mail.vo.MailVariableResponseVo;
import com.delivery.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 운영자 메일 관리 구현. 테스트 발송은 SMTP 호출이 있어 트랜잭션을 걸지 않는다.
 */
@Service
@RequiredArgsConstructor
public class MailAdminServiceImpl implements MailAdminService {

    private static final int HISTORY_PAGE_SIZE = 20;
    private static final Set<Integer> HISTORY_DAYS = Set.of(7, 30, 90);
    private static final int VALUE_MAX_LENGTH = 100;
    private static final int SUMMARY_MAX_LENGTH = 90;
    /** 동작하지 않는 예시 링크 — 미리보기·테스트 발송에서는 실제 토큰을 만들지 않는다. */
    private static final String SAMPLE_SETUP_PATH = "/owner/password/setup?token=example-preview";

    private final MailTemplateRepository mailTemplateRepository;
    private final MailAdminMapper mailAdminMapper;
    private final MailService mailService;
    private final UserService userService;
    private final AppMailProperties appMailProperties;
    private final FrontendProperties frontendProperties;
    private final CryptoProperties cryptoProperties;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<MailTemplateSummaryResponseVo> listTemplates() {
        return mailTemplateRepository.findAll(Sort.by("templateName")).stream()
                .map(t -> new MailTemplateSummaryResponseVo(t.getTemplateCode(), t.getTemplateName(), t.getSubject(),
                        t.getUpdatedAt()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MailTemplateDetailResponseVo getTemplate(String templateCode) {
        return toDetail(find(templateCode));
    }

    @Override
    @Transactional
    public MailTemplateDetailResponseVo updateTemplate(String templateCode, MailTemplateUpdateRequestVo request) {
        MailTemplateEntity template = find(templateCode);
        if (template.getVersion() != request.version().longValue()) {
            throw new BusinessException(ErrorCode.MAIL_TEMPLATE_CHANGED);
        }
        String subject = request.subject().strip();
        MailHtmlComposer.Composed body = MailHtmlComposer.compose(request.bodyHtml());
        MailTemplateRules.validate(subject, body, variables(templateCode));
        template.edit(subject, body.html(), body.text());
        try {
            mailTemplateRepository.saveAndFlush(template);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.MAIL_TEMPLATE_CHANGED);
        }
        return toDetail(template);
    }

    @Override
    @Transactional(readOnly = true)
    public MailPreviewResponseVo preview(String templateCode, MailPreviewRequestVo request) {
        find(templateCode);
        MailHtmlComposer.Composed body = MailHtmlComposer.compose(request.bodyHtml());
        Map<String, String> values = previewValues(templateCode, request.values());
        String text = MailServiceImpl.render(body.text(), values, false);
        String summary = text.replaceAll("\\s+", " ");
        return new MailPreviewResponseVo(appMailProperties.fromName(),
                MailServiceImpl.render(request.subject(), values, false),
                MailServiceImpl.render(body.html(), values, true),
                summary.substring(0, Math.min(summary.length(), SUMMARY_MAX_LENGTH)));
    }

    @Override
    public MailTestSendResponseVo testSend(String templateCode, MailPreviewRequestVo request, Long adminUserId) {
        find(templateCode);
        String subject = request.subject().strip();
        MailHtmlComposer.Composed body = MailHtmlComposer.compose(request.bodyHtml());
        MailTemplateRules.validate(subject, body, variables(templateCode));
        Map<String, String> values = previewValues(templateCode, request.values());
        String email = userService.findEmail(adminUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        boolean sent = mailService.sendTest(templateCode, adminUserId, email,
                MailServiceImpl.render(subject, values, false),
                MailServiceImpl.render(body.html(), values, true),
                MailServiceImpl.render(body.text(), values, false));
        return new MailTestSendResponseVo(sent);
    }

    @Override
    @Transactional(readOnly = true)
    public MailHistoryListResponseVo listHistories(String result, String q, Integer days, int page) {
        Boolean success = parseResult(result);
        if (days != null && !HISTORY_DAYS.contains(days)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "기간 값이 올바르지 않아요");
        }
        OffsetDateTime since = days == null ? null : OffsetDateTime.now(clock).minusDays(days);
        String emailHash = null;
        String nameLike = null;
        String keyword = q == null ? "" : q.trim();
        if (keyword.contains("@")) {
            emailHash = userService.hashEmail(keyword);
        } else if (!keyword.isEmpty()) {
            nameLike = SqlUtils.containsPattern(keyword);
        }
        MailHistoryCountsVo counts = mailAdminMapper.countHistories(emailHash, nameLike, since);
        long totalCount = success == null ? counts.all() : success ? counts.success() : counts.fail();
        int safePage = Math.max(page, 0);
        List<MailHistoryItemResponseVo> items = mailAdminMapper
                .findHistories(success, emailHash, nameLike, since, (long) safePage * HISTORY_PAGE_SIZE,
                        HISTORY_PAGE_SIZE)
                .stream()
                .map(this::toHistoryItem)
                .toList();
        int totalPages = (int) ((totalCount + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE);
        return new MailHistoryListResponseVo(items, safePage, totalPages, totalCount, counts);
    }

    private static Boolean parseResult(String result) {
        if (result == null || result.isBlank()) {
            return null;
        }
        return switch (result) {
            case "SUCCESS" -> true;
            case "FAIL" -> false;
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT, "결과 값이 올바르지 않아요");
        };
    }

    private MailHistoryItemResponseVo toHistoryItem(MailHistoryRowVo row) {
        String email = CryptoUtils.decrypt(row.recipientEmailEnc(), cryptoProperties.encryptSecretKey());
        return new MailHistoryItemResponseVo(row.historyId(), row.sentAt(), row.templateName(), row.userName(),
                MaskingUtils.maskEmail(email), row.success(), row.failureReason(), row.test());
    }

    private MailTemplateEntity find(String templateCode) {
        return mailTemplateRepository.findById(templateCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private List<MailVariableResponseVo> variables(String templateCode) {
        return MailTemplateRules.variablesOf(templateCode,
                OffsetDateTime.now(clock).atZoneSameInstant(ClockConfig.SERVICE_ZONE).toOffsetDateTime());
    }

    /** 치환문자마다 요청 값(100자 이하, 한 줄)이나 예시 값을 쓴다. setupUrl은 항상 서버의 예시 주소다. */
    private Map<String, String> previewValues(String templateCode, Map<String, String> requested) {
        Map<String, String> values = new HashMap<>();
        for (MailVariableResponseVo variable : variables(templateCode)) {
            String value = requested == null ? null : requested.get(variable.key());
            if (value != null && (value.length() > VALUE_MAX_LENGTH || value.lines().count() > 1)) {
                throw new BusinessException(ErrorCode.INVALID_INPUT,
                        variable.label() + "은(는) 한 줄로 100자까지 넣을 수 있어요");
            }
            values.put(variable.key(), value == null || value.isBlank() ? variable.sample() : value);
        }
        values.put("setupUrl", frontendProperties.frontendBaseUrl() + SAMPLE_SETUP_PATH);
        return values;
    }

    private MailTemplateDetailResponseVo toDetail(MailTemplateEntity template) {
        return new MailTemplateDetailResponseVo(template.getTemplateCode(), template.getTemplateName(),
                template.getSubject(), template.getUpdatedAt(), template.getBodyHtml(), template.getVersion(),
                variables(template.getTemplateCode()));
    }
}
