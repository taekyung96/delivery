package com.delivery.mail.service.impl;

import com.delivery.audit.service.AdminAuditService;
import com.delivery.audit.entity.AuditAction;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.config.ClockConfig;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.MaskingUtils;
import com.delivery.global.util.SqlUtils;
import com.delivery.mail.entity.CampaignStatus;
import com.delivery.mail.entity.ExcludeReason;
import com.delivery.mail.entity.MailCampaignEntity;
import com.delivery.mail.entity.MailCampaignRecipientEntity;
import com.delivery.mail.entity.MailTemplateEntity;
import com.delivery.mail.entity.RecipientSource;
import com.delivery.mail.entity.RecipientStatus;
import com.delivery.mail.entity.TemplateType;
import com.delivery.mail.mapper.MailAdminMapper;
import com.delivery.mail.repository.MailCampaignRecipientRepository;
import com.delivery.mail.repository.MailCampaignRepository;
import com.delivery.mail.repository.MailSendHistoryRepository;
import com.delivery.mail.repository.MailTemplateRepository;
import com.delivery.mail.service.MailCampaignService;
import com.delivery.mail.vo.MailCampaignCountsVo;
import com.delivery.mail.vo.MailCampaignCreateRequestVo;
import com.delivery.mail.vo.MailCampaignDetailResponseVo;
import com.delivery.mail.vo.MailCampaignListResponseVo;
import com.delivery.mail.vo.MailCampaignPreviewRequestVo;
import com.delivery.mail.vo.MailCampaignSendRequestVo;
import com.delivery.mail.vo.MailCampaignUpdateRequestVo;
import com.delivery.mail.vo.MailPreviewResponseVo;
import com.delivery.mail.vo.MailRecipientCountsVo;
import com.delivery.mail.vo.MailRecipientItemResponseVo;
import com.delivery.mail.vo.MailRecipientListResponseVo;
import com.delivery.mail.vo.MailRecipientRowVo;
import com.delivery.mail.vo.MailVariableResponseVo;
import com.delivery.user.entity.OwnerFilter;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerMailTargetVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MailCampaignServiceImpl implements MailCampaignService {

    private static final int PAGE_SIZE = 20;
    private static final String NAME_KEY = "userName";
    private static final String STORE_KEY = "storeName";

    private final MailCampaignRepository campaignRepository;
    private final MailCampaignRecipientRepository recipientRepository;
    private final MailTemplateRepository templateRepository;
    private final MailSendHistoryRepository historyRepository;
    private final MailAdminMapper mailAdminMapper;
    private final MailPreviewFactory previewFactory;
    private final MailDailyLimit dailyLimit;
    private final UserService userService;
    private final CryptoProperties cryptoProperties;
    private final JsonMapper jsonMapper;
    private final AdminAuditService adminAuditService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public MailCampaignListResponseVo list(String status, String q, int page) {
        String parsed = status == null || status.isBlank() ? null : parse(CampaignStatus.class, status).name();
        String nameLike = q == null || q.isBlank() ? null : SqlUtils.containsPattern(q.trim());
        MailCampaignCountsVo counts = mailAdminMapper.countCampaigns(nameLike);
        long total = parsed == null ? counts.all() : switch (CampaignStatus.valueOf(parsed)) {
            case DRAFT -> counts.draft();
            case SENDING -> counts.sending();
            case DONE -> counts.done();
        };
        int safePage = Math.max(page, 0);
        return new MailCampaignListResponseVo(
                mailAdminMapper.findCampaigns(parsed, nameLike, (long) safePage * PAGE_SIZE, PAGE_SIZE),
                safePage, totalPages(total), total, counts);
    }

    @Override
    @Transactional
    public MailCampaignDetailResponseVo create(MailCampaignCreateRequestVo request, Long adminUserId) {
        MailCampaignEntity campaign = new MailCampaignEntity(requireName(request.campaignName()), adminUserId);
        copyTemplate(campaign, request.templateCode());
        return toDetail(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional(readOnly = true)
    public MailCampaignDetailResponseVo get(Long campaignId) {
        return toDetail(find(campaignId));
    }

    @Override
    @Transactional
    public MailCampaignDetailResponseVo update(Long campaignId, MailCampaignUpdateRequestVo request) {
        MailCampaignEntity campaign = lock(campaignId);
        campaign.requireDraft();
        requireVersion(campaign, request.version());
        campaign.rename(requireName(request.campaignName()));
        if (!campaign.getTemplateCode().equals(request.templateCode())) {
            copyTemplate(campaign, request.templateCode());
            recipientRepository.deleteByCampaign(campaignId);
        } else {
            MailHtmlComposer.Composed body = MailHtmlComposer.compose(request.bodyHtml());
            campaign.editContent(request.subject().strip(), body.html(), body.text());
            campaign.chooseRecipients(
                    request.recipientSource() == null ? null : parse(RecipientSource.class, request.recipientSource()),
                    request.ownerFilter() == null ? null : parse(OwnerFilter.class, request.ownerFilter()),
                    json(commonValues(variables(campaign), request.commonValues())));
        }
        return toDetail(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional(readOnly = true)
    public MailPreviewResponseVo preview(Long campaignId, MailCampaignPreviewRequestVo request) {
        MailCampaignEntity campaign = find(campaignId);
        List<MailVariableResponseVo> variables = variables(campaign);
        String subject = request.subject() == null ? campaign.getSubject() : request.subject();
        String html = campaign.getBodyHtml();
        String text = campaign.getBodyText();
        if (request.bodyHtml() != null) {
            MailHtmlComposer.Composed body = MailHtmlComposer.compose(request.bodyHtml());
            html = body.html();
            text = body.text();
        }
        Map<String, String> values = new HashMap<>();
        variables.forEach(v -> values.put(v.key(), v.sample()));
        firstRecipientValues(campaign, variables,
                request.commonValues() == null ? readValues(campaign.getCommonValuesJson())
                        : commonValues(variables, request.commonValues()))
                .forEach((key, value) -> {
                    if (value != null && !value.isEmpty()) {
                        values.put(key, value);
                    }
                });
        return previewFactory.create(subject, html, text, values);
    }

    @Override
    @Transactional
    public MailCampaignDetailResponseVo upload(Long campaignId, String fileName, byte[] content) {
        MailCampaignEntity campaign = lock(campaignId);
        campaign.requireDraft();
        List<MailRecipientFileReader.Line> lines = MailRecipientFileReader.read(content, variables(campaign));
        Set<String> suspended = userService.findSuspendedEmailHashes(
                lines.stream().map(line -> hash(line.email())).toList());
        recipientRepository.deleteByCampaign(campaignId);
        recipientRepository.saveAll(lines.stream().map(line -> {
            String emailHash = hash(line.email());
            ExcludeReason reason = line.reason() == null && suspended.contains(emailHash)
                    ? ExcludeReason.SUSPENDED : line.reason();
            return recipient(campaignId, line.rowNo(), null, line.email(), emailHash, line.values(), reason,
                    line.variableKey());
        }).toList());
        campaign.uploaded(fileName);
        return toDetail(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional(readOnly = true)
    public MailRecipientListResponseVo recipients(Long campaignId, String status, String q, int page) {
        find(campaignId);
        String parsed = status == null || status.isBlank() ? null : parse(RecipientStatus.class, status).name();
        String keyword = q == null ? "" : q.trim();
        String emailHash = keyword.contains("@") ? hash(keyword) : null;
        String nameLike = emailHash == null && !keyword.isEmpty() ? SqlUtils.containsPattern(keyword) : null;
        long total = mailAdminMapper.countRecipients(campaignId, parsed, emailHash, nameLike);
        MailRecipientCountsVo counts = mailAdminMapper.countRecipientsByStatus(campaignId);
        int safePage = Math.max(page, 0);
        List<MailRecipientItemResponseVo> items = mailAdminMapper.findRecipients(campaignId, parsed, emailHash,
                        nameLike, (long) safePage * PAGE_SIZE, PAGE_SIZE)
                .stream()
                .map(this::toRecipientItem)
                .toList();
        return new MailRecipientListResponseVo(items, safePage, totalPages(total), total, counts);
    }

    @Override
    @Transactional
    public byte[] excludedFile(Long campaignId) {
        MailCampaignEntity campaign = find(campaignId);
        List<MailVariableResponseVo> variables = variables(campaign);
        Map<String, String> labels = new HashMap<>();
        variables.forEach(v -> labels.put(v.key(), v.label()));
        List<String> headers = MailRecipientWorkbook.headers(variables);
        headers.add(MailRecipientWorkbook.REASON_HEADER);
        List<List<String>> rows = recipientRepository
                .findByMailCampaignIdAndStatusOrderByRowNo(campaignId, RecipientStatus.EXCLUDED)
                .stream()
                .map(recipient -> {
                    Map<String, String> values = readValues(recipient.getValuesJson());
                    List<String> row = new ArrayList<>();
                    row.add(recipient.getRecipientEmail());
                    variables.forEach(v -> row.add(values.getOrDefault(v.key(), "")));
                    String column = labels.get(recipient.getExcludeVariableKey());
                    row.add((column == null ? "" : column + ": ") + recipient.getExcludeReason().getLabel());
                    return row;
                })
                .toList();
        adminAuditService.record(AuditAction.MAIL_EXCEL_DOWNLOAD, campaign.getCampaignName(),
                "확인 필요한 명단 " + rows.size() + "건");
        return MailRecipientWorkbook.write(headers, rows);
    }

    @Override
    @Transactional
    public MailCampaignDetailResponseVo send(Long campaignId, MailCampaignSendRequestVo request) {
        MailCampaignEntity campaign = lock(campaignId);
        campaign.requireDraft();
        requireVersion(campaign, request.version());
        List<MailVariableResponseVo> variables = variables(campaign);
        MailTemplateRules.validate(campaign.getSubject(), MailHtmlComposer.compose(campaign.getBodyHtml()), variables);
        if (campaign.getRecipientSource() == null) {
            throw MailTemplateRules.invalid("받는 사람을 골라 주세요");
        }
        List<MailCampaignRecipientEntity> built = null;
        long count;
        if (campaign.getRecipientSource() == RecipientSource.OWNER) {
            requireCommonValues(variables, readValues(campaign.getCommonValuesJson()));
            built = ownerRecipients(campaign, variables);
            count = built.stream().filter(r -> r.getStatus() == RecipientStatus.READY).count();
        } else {
            count = recipientRepository.countByMailCampaignIdAndStatus(campaignId, RecipientStatus.READY);
        }
        if (count == 0) {
            throw MailTemplateRules.invalid("보낼 수 있는 사람이 없어요");
        }
        if (count != request.recipientCount()) {
            throw new BusinessException(ErrorCode.MAIL_CAMPAIGN_CHANGED, "받는 사람 수가 바뀌었어요. 다시 확인해 주세요");
        }
        // 한도 검사 시점에는 이 캠페인이 아직 작성 중이라 대기 수에 들어가지 않는다
        dailyLimit.require(count);
        if (built != null) {
            recipientRepository.deleteByCampaign(campaignId);
            recipientRepository.saveAll(built);
        }
        campaign.startSending(OffsetDateTime.now(clock));
        String audience = campaign.getRecipientSource() == RecipientSource.OWNER ? "사장님 " : "";
        adminAuditService.record(AuditAction.MAIL_SEND, campaign.getCampaignName(),
                audience + count + "명에게 발송");
        return toDetail(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional
    public MailCampaignDetailResponseVo resendFailed(Long campaignId) {
        MailCampaignEntity campaign = lock(campaignId);
        List<MailCampaignRecipientEntity> failed = resendable(campaignId);
        if (campaign.getStatus() != CampaignStatus.DONE || failed.isEmpty()) {
            throw new BusinessException(ErrorCode.MAIL_CAMPAIGN_STATE);
        }
        dailyLimit.require(failed.size());
        failed.forEach(MailCampaignRecipientEntity::retry);
        campaign.reopen();
        adminAuditService.record(AuditAction.MAIL_RESEND_FAILED, campaign.getCampaignName(),
                failed.size() + "명에게 다시 발송");
        return toDetail(campaignRepository.saveAndFlush(campaign));
    }

    @Override
    @Transactional
    public void delete(Long campaignId) {
        MailCampaignEntity campaign = lock(campaignId);
        campaign.requireDeletable();
        recipientRepository.deleteByCampaign(campaignId);
        historyRepository.detachCampaign(campaignId);
        campaignRepository.delete(campaign);
        adminAuditService.record(AuditAction.CAMPAIGN_DELETE, campaign.getCampaignName(), null);
    }

    private List<MailCampaignRecipientEntity> resendable(Long campaignId) {
        return recipientRepository.findByMailCampaignIdAndStatusOrderByRowNo(campaignId, RecipientStatus.FAILED)
                .stream()
                .filter(r -> !MailCampaignRecipientEntity.FAILURE_REASON_UNKNOWN.equals(r.getFailureReason()))
                .toList();
    }

    /** 회원 명단을 지금 시점으로 만든다(저장 전). */
    private List<MailCampaignRecipientEntity> ownerRecipients(MailCampaignEntity campaign,
                                                              List<MailVariableResponseVo> variables) {
        Map<String, String> common = readValues(campaign.getCommonValuesJson());
        List<MailCampaignRecipientEntity> result = new ArrayList<>();
        for (OwnerMailTargetVo owner : userService.findMailTargets(ownerFilter(campaign))) {
            Map<String, String> values = ownerValues(owner, variables, common);
            ExcludeReason reason = null;
            String variableKey = null;
            for (MailVariableResponseVo variable : variables) {
                reason = MailRecipientFileReader.valueProblem(variable, values.get(variable.key()));
                if (reason != null) {
                    variableKey = variable.key();
                    break;
                }
            }
            result.add(recipient(campaign.getMailCampaignId(), result.size() + 1, owner.userId(), owner.userEmail(),
                    hash(owner.userEmail()), values, reason, variableKey));
        }
        return result;
    }

    private static OwnerFilter ownerFilter(MailCampaignEntity campaign) {
        return campaign.getOwnerFilter() == null ? OwnerFilter.ALL : campaign.getOwnerFilter();
    }

    private static Map<String, String> ownerValues(OwnerMailTargetVo owner, List<MailVariableResponseVo> variables,
                                                   Map<String, String> common) {
        Map<String, String> values = new LinkedHashMap<>();
        for (MailVariableResponseVo variable : variables) {
            String value = switch (variable.key()) {
                case NAME_KEY -> owner.userName();
                case STORE_KEY -> owner.storeName();
                default -> common.get(variable.key());
            };
            if ((value == null || value.isEmpty()) && !variable.required()) {
                value = variable.defaultValue();
            }
            values.put(variable.key(), value == null ? "" : value);
        }
        return values;
    }

    private Map<String, String> firstRecipientValues(MailCampaignEntity campaign,
                                                     List<MailVariableResponseVo> variables,
                                                     Map<String, String> common) {
        if (campaign.getStatus() == CampaignStatus.DRAFT && campaign.getRecipientSource() == RecipientSource.OWNER) {
            return userService.findMailTargets(ownerFilter(campaign)).stream()
                    .findFirst()
                    .map(owner -> ownerValues(owner, variables, common))
                    .orElse(common);
        }
        return recipientRepository
                .findFirstByMailCampaignIdAndStatusNotOrderByRowNo(campaign.getMailCampaignId(),
                        RecipientStatus.EXCLUDED)
                .map(r -> readValues(r.getValuesJson()))
                .orElse(common);
    }

    private MailCampaignRecipientEntity recipient(Long campaignId, int rowNo, Long userId, String email,
                                                  String emailHash, Map<String, String> values, ExcludeReason reason,
                                                  String variableKey) {
        String name = values.getOrDefault(NAME_KEY, "");
        return MailCampaignRecipientEntity.builder()
                .mailCampaignId(campaignId)
                .rowNo(rowNo)
                .userId(userId)
                .recipientName(name.substring(0, Math.min(name.length(), 50)))
                .recipientEmail(email)
                .recipientEmailHash(emailHash)
                .valuesJson(json(values))
                .excludeReason(reason)
                .excludeVariableKey(variableKey)
                .build();
    }

    /** 회원 발송에서 모두에게 넣는 값만 남긴다. 이름·가게 이름은 회원 정보를 쓴다. */
    private static Map<String, String> commonValues(List<MailVariableResponseVo> variables,
                                                    Map<String, String> requested) {
        Map<String, String> values = new LinkedHashMap<>();
        for (MailVariableResponseVo variable : variables) {
            String value = requested == null ? null : requested.get(variable.key());
            if (value == null || variable.key().equals(NAME_KEY) || variable.key().equals(STORE_KEY)) {
                continue;
            }
            MailTemplateRules.requireSingleLine(variable.label(), value.strip());
            values.put(variable.key(), value.strip());
        }
        return values;
    }

    private static void requireCommonValues(List<MailVariableResponseVo> variables, Map<String, String> common) {
        for (MailVariableResponseVo v : variables) {
            if (v.required() && !v.key().equals(NAME_KEY) && !v.key().equals(STORE_KEY)
                    && common.getOrDefault(v.key(), "").isEmpty()) {
                throw MailTemplateRules.invalid("\"" + v.label() + "\"에 넣을 값을 입력해 주세요");
            }
        }
    }

    private void copyTemplate(MailCampaignEntity campaign, String templateCode) {
        MailTemplateEntity template = templateRepository.findById(templateCode)
                .filter(t -> t.isUsable() && t.getTemplateType() == TemplateType.CAMPAIGN)
                .orElseThrow(() -> MailTemplateRules.invalid("캠페인용 템플릿을 골라 주세요"));
        campaign.useTemplate(templateCode, template.getSubject(), template.getBodyHtml(), template.getBodyText(),
                json(MailTemplateRules.variablesOf(template,
                        OffsetDateTime.now(clock).atZoneSameInstant(ClockConfig.SERVICE_ZONE).toOffsetDateTime())));
    }

    private MailCampaignDetailResponseVo toDetail(MailCampaignEntity campaign) {
        Long id = campaign.getMailCampaignId();
        List<MailVariableResponseVo> variables = variables(campaign);
        MailRecipientCountsVo counts = mailAdminMapper.countRecipientsByStatus(id);
        long ready = counts.ready();
        long excluded = counts.excluded();
        boolean draft = campaign.getStatus() == CampaignStatus.DRAFT;
        if (draft && campaign.getRecipientSource() == null) {
            ready = 0;
            excluded = 0;
        } else if (draft && campaign.getRecipientSource() == RecipientSource.OWNER) {
            // 작성 중에는 저장하지 않고 인원수만 계산한다
            List<MailCampaignRecipientEntity> built = ownerRecipients(campaign, variables);
            ready = built.stream().filter(r -> r.getStatus() == RecipientStatus.READY).count();
            excluded = built.size() - ready;
        }
        return new MailCampaignDetailResponseVo(id, campaign.getCampaignName(), campaign.getTemplateCode(),
                templateRepository.findById(campaign.getTemplateCode())
                        .map(MailTemplateEntity::getTemplateName)
                        .orElse(""),
                campaign.getStatus().name(), campaign.getVersion(), campaign.getSubject(), campaign.getBodyHtml(),
                variables,
                campaign.getRecipientSource() == null ? null : campaign.getRecipientSource().name(),
                campaign.getOwnerFilter() == null ? null : campaign.getOwnerFilter().name(),
                readValues(campaign.getCommonValuesJson()), campaign.getUploadFileName(),
                campaign.getUploadFileName() == null ? 0 : counts.all(), ready, excluded, counts.sent(),
                counts.failed(), counts.ready() - counts.sent() - counts.failed(),
                draft ? 0 : resendable(id).size(), campaign.getStartedAt());
    }

    private MailRecipientItemResponseVo toRecipientItem(MailRecipientRowVo row) {
        String email = decrypt(row.recipientEmailEnc());
        ExcludeReason reason = row.excludeReason() == null ? null : ExcludeReason.valueOf(row.excludeReason());
        return new MailRecipientItemResponseVo(row.recipientId(), row.rowNo(), row.recipientName(),
                reason == ExcludeReason.INVALID_EMAIL ? email : MaskingUtils.maskEmail(email),
                readValues(decrypt(row.valuesEnc())), row.status(), row.excludeReason(),
                reason == null ? null : reason.getLabel(), row.excludeVariableKey(), row.failureReason(),
                row.sentAt());
    }

    private String decrypt(String encrypted) {
        return CryptoUtils.decrypt(encrypted, cryptoProperties.encryptSecretKey());
    }

    private String hash(String email) {
        return userService.hashEmail(email);
    }

    private String json(Object value) {
        return jsonMapper.writeValueAsString(value);
    }

    private Map<String, String> readValues(String json) {
        return json == null ? Map.of() : jsonMapper.readValue(json, new TypeReference<Map<String, String>>() {
        });
    }

    private List<MailVariableResponseVo> variables(MailCampaignEntity campaign) {
        return jsonMapper.readValue(campaign.getVariablesJson(),
                new TypeReference<List<MailVariableResponseVo>>() {
                });
    }

    private MailCampaignEntity find(Long campaignId) {
        return campaignRepository.findById(campaignId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private MailCampaignEntity lock(Long campaignId) {
        return campaignRepository.findForUpdate(campaignId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private static void requireVersion(MailCampaignEntity campaign, long version) {
        if (campaign.getVersion() != version) {
            throw new BusinessException(ErrorCode.MAIL_CAMPAIGN_CHANGED);
        }
    }

    private static String requireName(String name) {
        String stripped = name.strip();
        if (stripped.isEmpty()) {
            throw MailTemplateRules.invalid("캠페인 이름을 입력해 주세요");
        }
        return stripped;
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value) {
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private static int totalPages(long total) {
        return PageResponseVo.totalPages(total, PAGE_SIZE);
    }
}
