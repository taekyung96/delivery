package com.delivery.mail.service.impl;

import java.time.LocalDate;
import java.util.Objects;
import java.util.ArrayList;
import com.delivery.auth.service.PasswordSetupMailer;
import com.delivery.adminrole.vo.AdminScope;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.audit.entity.AuditAction;
import com.delivery.global.config.ClockConfig;
import com.delivery.global.config.FrontendProperties;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.MaskingUtils;
import com.delivery.global.util.DatePeriod;
import com.delivery.global.util.SqlUtils;
import com.delivery.mail.entity.MailTemplateEntity;
import com.delivery.mail.entity.MailTemplateVariable;
import com.delivery.mail.entity.TemplateType;
import com.delivery.mail.vo.MailTemplateCreateRequestVo;
import com.delivery.mail.vo.MailVariableRequestVo;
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
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 운영자 메일 관리 구현. 테스트 발송은 SMTP 호출이 있어 트랜잭션을 걸지 않는다.
 */
@Service
@RequiredArgsConstructor
public class MailAdminServiceImpl implements MailAdminService {

    private static final int HISTORY_PAGE_SIZE = 20;
    /** 동작하지 않는 예시 토큰 — 미리보기·테스트 발송에서는 실제 토큰을 만들지 않는다. */
    private static final String SAMPLE_SETUP_TOKEN = "example-preview";

    private final MailTemplateRepository mailTemplateRepository;
    private final MailAdminMapper mailAdminMapper;
    private final MailService mailService;
    private final UserService userService;
    private final MailPreviewFactory mailPreviewFactory;
    private final FrontendProperties frontendProperties;
    private final CryptoProperties cryptoProperties;
    private final AdminAuditService adminAuditService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<MailTemplateSummaryResponseVo> listTemplates() {
        return mailTemplateRepository.findAll(Sort.by("templateName")).stream()
                .filter(MailTemplateEntity::isUsable)
                .map(t -> new MailTemplateSummaryResponseVo(t.getTemplateCode(), t.getTemplateName(), t.getSubject(),
                        t.getUpdatedAt(), t.getTemplateType().name(),
                        variables(t).stream().map(MailVariableResponseVo::label).toList()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MailTemplateDetailResponseVo getTemplate(String templateCode) {
        return toDetail(find(templateCode));
    }

    @Override
    @Transactional
    public MailTemplateDetailResponseVo createTemplate(MailTemplateCreateRequestVo request) {
        MailTemplateEntity template = MailTemplateEntity.campaign(
                "CAMPAIGN_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        define(template, request.templateName(), request.variables());
        applyContent(template, request.subject(), request.bodyHtml());
        MailTemplateEntity saved = mailTemplateRepository.saveAndFlush(template);
        adminAuditService.record(AuditAction.TEMPLATE_CREATE, saved.getTemplateName(), null);
        return toDetail(saved);
    }

    @Override
    @Transactional
    public MailTemplateDetailResponseVo updateTemplate(String templateCode, MailTemplateUpdateRequestVo request) {
        MailTemplateEntity template = find(templateCode);
        if (template.getVersion() != request.version().longValue()) {
            throw new BusinessException(ErrorCode.MAIL_TEMPLATE_CHANGED);
        }
        String oldName = template.getTemplateName();
        List<MailTemplateVariable> oldVariables = List.copyOf(template.getVariables());
        String oldSubject = template.getSubject();
        String oldBody = template.getBodyHtml();
        if (request.templateName() != null || request.variables() != null) {
            requireCampaign(template);
            define(template, request.templateName(), request.variables());
        }
        applyContent(template, request.subject(), request.bodyHtml());
        try {
            mailTemplateRepository.saveAndFlush(template);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.MAIL_TEMPLATE_CHANGED);
        }
        // 내용은 남기지 않고 바뀐 항목 이름만 기록한다
        List<String> changed = new ArrayList<>();
        if (!Objects.equals(oldName, template.getTemplateName())) {
            changed.add("이름");
        }
        if (!oldVariables.equals(List.copyOf(template.getVariables()))) {
            changed.add("치환문자");
        }
        if (!Objects.equals(oldSubject, template.getSubject())) {
            changed.add("제목");
        }
        if (!Objects.equals(oldBody, template.getBodyHtml())) {
            changed.add("본문");
        }
        adminAuditService.record(AuditAction.TEMPLATE_UPDATE, template.getTemplateName(),
                changed.isEmpty() ? null : String.join(", ", changed));
        return toDetail(template);
    }

    @Override
    @Transactional
    public void deleteTemplate(String templateCode) {
        MailTemplateEntity template = find(templateCode);
        requireCampaign(template);
        template.hide();
        adminAuditService.record(AuditAction.TEMPLATE_DELETE, template.getTemplateName(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] recipientForm(String templateCode) {
        MailTemplateEntity template = find(templateCode);
        requireCampaign(template);
        return MailRecipientWorkbook.form(variables(template));
    }

    @Override
    @Transactional(readOnly = true)
    public MailPreviewResponseVo preview(String templateCode, MailPreviewRequestVo request) {
        List<MailVariableResponseVo> variables = draftVariables(templateCode, request);
        MailHtmlComposer.Composed body = MailHtmlComposer.compose(request.bodyHtml());
        Map<String, String> values = previewValues(templateCode, variables, request.values());
        return mailPreviewFactory.create(request.subject(), body.html(), body.text(), values);
    }

    @Override
    public MailTestSendResponseVo testSend(String templateCode, MailPreviewRequestVo request, Long adminUserId) {
        List<MailVariableResponseVo> variables = draftVariables(templateCode, request);
        String subject = request.subject().strip();
        MailHtmlComposer.Composed body = MailHtmlComposer.compose(request.bodyHtml());
        MailTemplateRules.validate(subject, body, variables);
        Map<String, String> values = previewValues(templateCode, variables, request.values());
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
    public MailHistoryListResponseVo listHistories(AdminScope scope, String result, String q, LocalDate from,
            LocalDate to, int page) {
        Boolean success = parseResult(result);
        DatePeriod period = DatePeriod.of(from, to);
        String emailHash = null;
        String nameLike = null;
        String keyword = q == null ? "" : q.trim();
        if (keyword.contains("@")) {
            emailHash = userService.hashEmail(keyword);
        } else if (!keyword.isEmpty()) {
            nameLike = SqlUtils.containsPattern(keyword);
        }
        MailHistoryCountsVo counts = mailAdminMapper.countHistories(scope, emailHash, nameLike, period);
        long totalCount = success == null ? counts.all() : success ? counts.success() : counts.fail();
        int safePage = Math.max(page, 0);
        List<MailHistoryItemResponseVo> items = mailAdminMapper
                .findHistories(scope, success, emailHash, nameLike, period, (long) safePage * HISTORY_PAGE_SIZE,
                        HISTORY_PAGE_SIZE)
                .stream()
                .map(this::toHistoryItem)
                .toList();
        int totalPages = PageResponseVo.totalPages(totalCount, HISTORY_PAGE_SIZE);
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
        return new MailHistoryItemResponseVo(row.historyId(), row.sentAt(), row.templateName(), row.campaignName(), row.userName(),
                MaskingUtils.maskEmail(email), row.success(), row.failureReason(), row.test());
    }

    private MailTemplateEntity find(String templateCode) {
        return mailTemplateRepository.findById(templateCode)
                .filter(MailTemplateEntity::isUsable)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private static void requireCampaign(MailTemplateEntity template) {
        if (template.getTemplateType() != TemplateType.CAMPAIGN) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "자동 발송 템플릿은 내용만 고칠 수 있어요");
        }
    }

    private void define(MailTemplateEntity template, String templateName, List<MailVariableRequestVo> requested) {
        String name = templateName == null ? "" : templateName.strip();
        if (name.isEmpty() || requested == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "템플릿 이름을 입력해 주세요");
        }
        Set<String> existing = template.getVariables().stream()
                .map(MailTemplateVariable::variableKey)
                .collect(Collectors.toSet());
        List<MailTemplateVariable> next = MailTemplateRules.definitions(requested, existing,
                template.getLastVariableNo());
        int lastNo = next.stream()
                .mapToInt(v -> MailTemplateRules.numberOf(v.variableKey()))
                .reduce(template.getLastVariableNo(), Math::max);
        template.changeDefinition(name, next, lastNo);
    }

    private void applyContent(MailTemplateEntity template, String rawSubject, String bodyHtml) {
        String subject = rawSubject.strip();
        MailHtmlComposer.Composed body = MailHtmlComposer.compose(bodyHtml);
        MailTemplateRules.validate(subject, body, variables(template));
        template.edit(subject, body.html(), body.text());
    }

    /** 저장 전 치환문자 정의가 있으면(캠페인용) 그것을, 없으면 저장된 것을 쓴다. */
    private List<MailVariableResponseVo> draftVariables(String templateCode, MailPreviewRequestVo request) {
        MailTemplateEntity template = templateCode == null ? null : find(templateCode);
        if (template != null && (request.variables() == null || template.getTemplateType() != TemplateType.CAMPAIGN)) {
            return variables(template);
        }
        List<MailVariableRequestVo> requested = request.variables() == null ? List.of() : request.variables();
        MailTemplateRules.definitions(requested,
                requested.stream().map(MailVariableRequestVo::key).collect(Collectors.toSet()), 0);
        return MailTemplateRules.campaignVariables(requested);
    }

    private List<MailVariableResponseVo> variables(MailTemplateEntity template) {
        return MailTemplateRules.variablesOf(template,
                OffsetDateTime.now(clock).atZoneSameInstant(ClockConfig.SERVICE_ZONE).toOffsetDateTime());
    }

    /** 치환문자마다 요청 값이나 예시 값을 쓴다. setupUrl은 항상 서버의 예시 주소다. */
    private Map<String, String> previewValues(String templateCode, List<MailVariableResponseVo> variables,
            Map<String, String> requested) {
        Map<String, String> values = new HashMap<>();
        for (MailVariableResponseVo variable : variables) {
            String value = requested == null ? null : requested.get(variable.key());
            if (value != null) {
                MailTemplateRules.requireSingleLine(variable.label(), value);
            }
            values.put(variable.key(), value == null || value.isBlank() ? variable.sample() : value);
        }
        values.put("setupUrl", frontendProperties.frontendBaseUrl()
                + PasswordSetupMailer.setupPath(templateCode) + SAMPLE_SETUP_TOKEN);
        return values;
    }

    private MailTemplateDetailResponseVo toDetail(MailTemplateEntity template) {
        return new MailTemplateDetailResponseVo(template.getTemplateCode(), template.getTemplateName(),
                template.getSubject(), template.getUpdatedAt(), template.getTemplateType().name(),
                template.getBodyHtml(), template.getVersion(), variables(template),
                template.getLastVariableNo() + 1);
    }
}
