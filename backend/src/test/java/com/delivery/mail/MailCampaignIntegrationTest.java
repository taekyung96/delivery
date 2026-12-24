package com.delivery.mail;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.support.AdminContext;
import com.delivery.global.exception.BusinessException;
import com.delivery.mail.service.MailAdminService;
import com.delivery.mail.service.MailCampaignDispatcher;
import com.delivery.mail.service.MailCampaignService;
import com.delivery.mail.vo.MailCampaignCreateRequestVo;
import com.delivery.mail.vo.MailCampaignDetailResponseVo;
import com.delivery.mail.vo.MailCampaignSendRequestVo;
import com.delivery.mail.vo.MailCampaignUpdateRequestVo;
import com.delivery.mail.vo.MailPreviewRequestVo;
import com.delivery.mail.vo.MailTemplateCreateRequestVo;
import com.delivery.mail.vo.MailTemplateDetailResponseVo;
import com.delivery.mail.vo.MailVariableRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.service.UserService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * 캠페인의 저장·발송 흐름을 실제 DB로 확인한다. 예약 작업은 꺼져 있고 작업 메서드를 직접 부른다.
 * 동시 실행을 확인하므로 롤백하지 않고 만든 행을 지운다.
 */
@SpringBootTest(properties = "spring.mail.password=test-only")
@Tag(TestTags.INTEGRATION)
class MailCampaignIntegrationTest {

    @Autowired
    private MailAdminService mailAdminService;
    @Autowired
    private MailCampaignService campaignService;
    @Autowired
    private MailCampaignDispatcher dispatcher;
    @Autowired
    private UserService userService;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoBean
    private JavaMailSender mailSender;

    private Long adminId;
    private String originalLimit;
    private MailTemplateDetailResponseVo template;

    @BeforeEach
    void setUp() {
        adminId = userService.createOwnerWithPassword(UUID.randomUUID() + "@example.com", "OwnerPass1!", "캠페인테스트")
                .userId();
        AdminContext.login(adminId);
        originalLimit = jdbc.queryForObject(
                "SELECT setting_value FROM tb_system_setting WHERE setting_key = 'MAIL_DAILY_LIMIT'", String.class);
        setLimit("2000");
        given(mailSender.createMimeMessage())
                .willAnswer(invocation -> new MimeMessage(Session.getInstance(new Properties())));
        template = mailAdminService.createTemplate(new MailTemplateCreateRequestVo("점검 안내",
                "{userName}님 {storeName}", "<p>{storeName} {v1}</p>",
                List.of(new MailVariableRequestVo("storeName", "가게 이름", "역삼점", true, null),
                        new MailVariableRequestVo("v1", "담당자", null, false, "고객센터"))));
    }

    @AfterEach
    void cleanUp() {
        String code = template.templateCode();
        AdminContext.clear();
        setLimit(originalLimit);
        jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", adminId);
        jdbc.update("DELETE FROM tb_mail_send_history WHERE template_code = ? OR user_id = ?", code, adminId);
        jdbc.update("DELETE FROM tb_mail_campaign_recipient WHERE mail_campaign_id IN "
                + "(SELECT mail_campaign_id FROM tb_mail_campaign WHERE template_code = ?)", code);
        jdbc.update("DELETE FROM tb_mail_campaign WHERE template_code = ?", code);
        jdbc.update("DELETE FROM tb_mail_template_variable WHERE template_code = ?", code);
        jdbc.update("DELETE FROM tb_mail_template WHERE template_code = ?", code);
        jdbc.update("DELETE FROM tb_user_password_history WHERE user_id = ?", adminId);
        jdbc.update("DELETE FROM tb_user WHERE user_id = ?", adminId);
    }

    private void setLimit(String value) {
        jdbc.update("UPDATE tb_system_setting SET setting_value = ? WHERE setting_key = 'MAIL_DAILY_LIMIT'", value);
    }

    private MailCampaignDetailResponseVo uploadedCampaign() {
        MailCampaignDetailResponseVo campaign = campaignService.create(
                new MailCampaignCreateRequestVo("12월 점검", template.templateCode()), adminId);
        String csv = "이메일,이름,가게 이름,담당자\n"
                + "a@example.com,가,하나점,\n"
                + "b@example.com,나,둘점,박\n"
                + "틀린주소,다,셋점,\n";
        return campaignService.upload(campaign.campaignId(), "명단.csv", csv.getBytes(StandardCharsets.UTF_8));
    }

    private MailCampaignDetailResponseVo send(MailCampaignDetailResponseVo draft) {
        return campaignService.send(draft.campaignId(), new MailCampaignSendRequestVo(draft.version(), 2));
    }

    private long historyCount() {
        return jdbc.queryForObject("SELECT count(*) FROM tb_mail_send_history WHERE template_code = ?", Long.class,
                template.templateCode());
    }

    @Test
    void createUploadSendDispatch_partialFailureThenResend() {
        MailCampaignDetailResponseVo draft = uploadedCampaign();
        assertThat(draft.readyCount()).isEqualTo(2);
        assertThat(draft.excludedCount()).isEqualTo(1);
        assertThat(campaignService.recipients(draft.campaignId(), "EXCLUDED", null, 0).items())
                .singleElement().extracting(item -> item.email()).isEqualTo("틀린주소");
        assertThat(campaignService.recipients(draft.campaignId(), null, "a@example.com", 0).totalCount()).isEqualTo(1);
        assertThat(campaignService.excludedFile(draft.campaignId())).isNotEmpty();
        assertThatThrownBy(() -> campaignService.send(draft.campaignId(),
                new MailCampaignSendRequestVo(draft.version(), 3))).isInstanceOf(BusinessException.class);

        assertThat(send(draft).status()).isEqualTo("SENDING");
        willDoNothing().willThrow(new MailSendException("x")).given(mailSender).send(any(MimeMessage.class));
        dispatcher.dispatch();

        MailCampaignDetailResponseVo done = campaignService.get(draft.campaignId());
        assertThat(done.status()).isEqualTo("DONE");
        assertThat(done.sentCount()).isEqualTo(1);
        assertThat(done.failedCount()).isEqualTo(1);
        assertThat(done.resendableCount()).isEqualTo(1);
        assertThat(historyCount()).isEqualTo(2);
        assertThat(campaignService.list(null, "12월 점검", 0).items()).isNotEmpty();
        assertThat(mailAdminService.listHistories(new AdminScope(0L, 1, true), null, "b@example.com", null, null, 0).items())
                .anySatisfy(item -> assertThat(item.campaignName()).isEqualTo("12월 점검"));

        willDoNothing().given(mailSender).send(any(MimeMessage.class));
        campaignService.resendFailed(draft.campaignId());
        dispatcher.dispatch();
        assertThat(campaignService.get(draft.campaignId()).sentCount()).isEqualTo(2);

        campaignService.delete(draft.campaignId());
        assertThat(historyCount()).isEqualTo(3);
        assertThatThrownBy(() -> campaignService.get(draft.campaignId())).isInstanceOf(BusinessException.class);
    }

    @Test
    void concurrentSendAndDispatch_sendEachPersonOnce() {
        MailCampaignDetailResponseVo draft = uploadedCampaign();
        List<CompletableFuture<Boolean>> sends = List.of(1, 2).stream()
                .map(i -> CompletableFuture.supplyAsync(() -> {
                    AdminContext.login(adminId);
                    try {
                        return send(draft);
                    } finally {
                        AdminContext.clear();
                    }
                }).handle((result, e) -> e == null))
                .toList();
        assertThat(sends.stream().map(CompletableFuture::join).filter(ok -> ok)).hasSize(1);
        assertThatThrownBy(() -> campaignService.delete(draft.campaignId())).isInstanceOf(BusinessException.class);
        willAnswer(invocation -> {
            Thread.sleep(200);
            return null;
        }).given(mailSender).send(any(MimeMessage.class));

        CompletableFuture.allOf(CompletableFuture.runAsync(dispatcher::dispatch),
                CompletableFuture.runAsync(dispatcher::dispatch)).join();

        verify(mailSender, times(2)).send(any(MimeMessage.class));
        assertThat(historyCount()).isEqualTo(2);
        assertThat(campaignService.get(draft.campaignId()).status()).isEqualTo("DONE");
    }

    @Test
    void staleSending_isFailedAsUnknown_andNotResent() {
        MailCampaignDetailResponseVo draft = uploadedCampaign();
        send(draft);
        jdbc.update("UPDATE tb_mail_campaign_recipient SET recipient_status = 'SENDING', "
                + "claimed_at = now() - interval '11 minutes' WHERE mail_campaign_id = ? "
                + "AND recipient_status = 'READY'", draft.campaignId());

        dispatcher.dispatch();

        MailCampaignDetailResponseVo done = campaignService.get(draft.campaignId());
        assertThat(done.status()).isEqualTo("DONE");
        assertThat(done.failedCount()).isEqualTo(2);
        assertThat(done.resendableCount()).isZero();
        assertThatThrownBy(() -> campaignService.resendFailed(draft.campaignId()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void ownerRecipients_useCommonValues_andTemplateDeleteKeepsCampaign() {
        MailCampaignDetailResponseVo draft = campaignService.create(
                new MailCampaignCreateRequestVo("회원 안내", template.templateCode()), adminId);
        MailCampaignDetailResponseVo saved = campaignService.update(draft.campaignId(),
                new MailCampaignUpdateRequestVo("회원 안내", template.templateCode(), draft.subject(), draft.bodyHtml(),
                        "OWNER", "ALL", java.util.Map.of("v1", "박"), draft.version()));
        // 가게가 없는 사장님은 필수 값 "가게 이름"이 없어 제외된다
        assertThat(saved.excludedCount()).isPositive();
        assertThat(campaignService.preview(draft.campaignId(),
                new com.delivery.mail.vo.MailCampaignPreviewRequestVo(null, null, null)).subject()).contains("님");

        mailAdminService.deleteTemplate(template.templateCode());

        assertThat(mailAdminService.listTemplates())
                .noneMatch(item -> item.templateCode().equals(template.templateCode()));
        assertThatThrownBy(() -> mailAdminService.getTemplate(template.templateCode()))
                .isInstanceOf(BusinessException.class);
        assertThat(campaignService.get(draft.campaignId()).templateName()).isEqualTo("점검 안내");
    }

    @Test
    void newTemplate_testSend_recordsHistoryWithoutTemplate_andSystemTemplateCannotBeDeleted() {
        assertThat(mailAdminService.testSend(null, new MailPreviewRequestVo("{v1} 안내", "<p>{userName}</p>", null,
                List.of(new MailVariableRequestVo("v1", "담당자", "박", true, null))), adminId).sent()).isTrue();
        assertThat(mailAdminService.listHistories(new AdminScope(0L, 1, true), null, "캠페인테스트", null, null, 0).items())
                .anySatisfy(item -> assertThat(item.templateName()).isEqualTo("저장 전 템플릿"));
        assertThatThrownBy(() -> mailAdminService.deleteTemplate("OWNER_PASSWORD_SETUP"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void dailyLimit_rejectsWhenExceeded() {
        MailCampaignDetailResponseVo draft = uploadedCampaign();
        jdbc.update("INSERT INTO tb_mail_send_history (template_code, recipient_email_enc, success_yn, sent_at) "
                + "SELECT ?, 'x', 'Y', now() FROM generate_series(1, 2000)", template.templateCode());

        assertThatThrownBy(() -> send(draft)).hasMessageContaining("명까지 보낼 수 있어요");
    }
}
