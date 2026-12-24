package com.delivery.audit;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.global.config.ClockConfig;
import com.delivery.mail.service.MailAdminService;
import com.delivery.mail.service.MailCampaignDispatcher;
import com.delivery.mail.service.MailCampaignService;
import com.delivery.mail.vo.MailCampaignCreateRequestVo;
import com.delivery.mail.vo.MailCampaignDetailResponseVo;
import com.delivery.mail.vo.MailCampaignSendRequestVo;
import com.delivery.mail.vo.MailTemplateCreateRequestVo;
import com.delivery.mail.vo.MailTemplateDetailResponseVo;
import com.delivery.mail.vo.MailTemplateUpdateRequestVo;
import com.delivery.mail.vo.MailVariableRequestVo;
import com.delivery.support.AdminContext;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 작업 기록과 시스템 설정. 기록이 작업과 함께 커밋·롤백되는지 봐야 해서 롤백하지 않고 만든 행을 지운다.
 */
@SpringBootTest(properties = "spring.mail.password=test-only")
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class AdminAuditIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private MailAdminService mailAdminService;
    @Autowired
    private MailCampaignService campaignService;
    @Autowired
    private MailCampaignDispatcher dispatcher;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoBean
    private JavaMailSender mailSender;

    private final String marker = "it" + UUID.randomUUID().toString().substring(0, 8);
    private final List<Long> userIds = new ArrayList<>();
    private final List<String> templateCodes = new ArrayList<>();
    private Long adminId;
    private Cookie admin;
    private Map<String, Object> originalLimit;

    @BeforeEach
    void setUp() {
        given(mailSender.createMimeMessage())
                .willAnswer(invocation -> new MimeMessage(Session.getInstance(new Properties())));
        originalLimit = jdbc.queryForMap("SELECT setting_value, updated_by_user_id, updated_at "
                + "FROM tb_system_setting WHERE setting_key = 'MAIL_DAILY_LIMIT'");
        String email = UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        adminId = userService.findCredentialByEmail(email).orElseThrow().userId();
        userIds.add(adminId);
        jdbc.update("UPDATE tb_user SET user_name = ?, password_change_required_yn = 'N' WHERE user_id = ?",
                marker + "운영", adminId);
        admin = cookie(adminId, UserRole.ADMIN);
    }

    @AfterEach
    void cleanUp() {
        AdminContext.clear();
        jdbc.update("UPDATE tb_system_setting SET setting_value = ?, updated_by_user_id = ?, updated_at = ? "
                        + "WHERE setting_key = 'MAIL_DAILY_LIMIT'", originalLimit.get("setting_value"),
                originalLimit.get("updated_by_user_id"), originalLimit.get("updated_at"));
        for (String code : templateCodes) {
            jdbc.update("DELETE FROM tb_mail_send_history WHERE template_code = ?", code);
            jdbc.update("DELETE FROM tb_mail_campaign_recipient WHERE mail_campaign_id IN "
                    + "(SELECT mail_campaign_id FROM tb_mail_campaign WHERE template_code = ?)", code);
            jdbc.update("DELETE FROM tb_mail_campaign WHERE template_code = ?", code);
            jdbc.update("DELETE FROM tb_mail_template_variable WHERE template_code = ?", code);
            jdbc.update("DELETE FROM tb_mail_template WHERE template_code = ?", code);
        }
        for (Long userId : userIds) {
            jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbc.update("DELETE FROM tb_mail_send_history WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_password_setup_token WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private Cookie cookie(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        request.with(csrf()).cookie(admin).header("Idempotency-Key", UUID.randomUUID().toString())
                .with(servlet -> {
                    servlet.setRemoteAddr(AdminContext.CLIENT_IP);
                    return servlet;
                });
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private List<Map<String, Object>> audits() {
        return jdbc.queryForList("SELECT audit_action, target_name, audit_detail, client_ip FROM tb_admin_audit_log "
                + "WHERE admin_user_id = ? ORDER BY admin_audit_log_id", adminId);
    }

    private Long registerOwner(String email) throws Exception {
        send(post("/api/admin/owners"), "{\"email\":\"%s\",\"userName\":\"%s\"}".formatted(email, marker))
                .andExpect(status().isOk());
        Long ownerId = jdbc.queryForObject("SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class,
                userService.hashEmail(email));
        userIds.add(ownerId);
        return ownerId;
    }

    @Test
    void accountActions_recordOnce_withoutEmailOrLink() throws Exception {
        String email = UUID.randomUUID() + "@test.com";
        Long ownerId = registerOwner(email);
        send(post("/api/admin/owners/" + ownerId + "/password-setup-link"), null).andExpect(status().isOk());
        send(post("/api/admin/users/" + ownerId + "/suspend"), null).andExpect(status().isOk());
        // 정지된 계정의 재발송은 실패하고 기록이 없다
        send(post("/api/admin/owners/" + ownerId + "/password-setup-link"), null).andExpect(status().isForbidden());
        send(post("/api/admin/users/" + ownerId + "/activate"), null).andExpect(status().isOk());
        send(post("/api/admin/owners"), "{\"email\":\"%s\",\"userName\":\"중복\"}".formatted(email))
                .andExpect(status().isConflict());

        assertThat(audits()).extracting(row -> row.get("audit_action")).containsExactly(
                "OWNER_REGISTER", "OWNER_SETUP_LINK_RESEND", "ACCOUNT_SUSPEND", "ACCOUNT_ACTIVATE");
        assertThat(audits()).allSatisfy(row -> {
            assertThat(row.get("target_name")).isEqualTo(marker + " 사장님");
            assertThat(row.get("client_ip")).isEqualTo(AdminContext.CLIENT_IP);
        });
        assertThat(audits().toString()).doesNotContain(email, "token", "http", "@");
    }

    @Test
    void idempotentReplay_recordsOnce() throws Exception {
        String email = UUID.randomUUID() + "@test.com";
        String key = UUID.randomUUID().toString();
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/admin/owners").with(csrf()).cookie(admin).header("Idempotency-Key", key)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"%s\",\"userName\":\"%s\"}".formatted(email, marker)))
                    .andExpect(status().isOk());
        }
        userIds.add(jdbc.queryForObject("SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class,
                userService.hashEmail(email)));

        assertThat(audits()).hasSize(1);
    }

    private MailTemplateDetailResponseVo createTemplate() {
        MailTemplateDetailResponseVo template = mailAdminService.createTemplate(new MailTemplateCreateRequestVo(
                marker + " 안내", "{v1}님", "<p>{v1}</p>",
                List.of(new MailVariableRequestVo("v1", "담당자", "손님", true, null))));
        templateCodes.add(template.templateCode());
        return template;
    }

    private MailCampaignDetailResponseVo uploadedCampaign(MailTemplateDetailResponseVo template) {
        MailCampaignDetailResponseVo campaign = campaignService.create(
                new MailCampaignCreateRequestVo(marker + " 발송", template.templateCode()), adminId);
        String csv = "이메일,이름,담당자\na@example.com,가,박\nb@example.com,나,박\n";
        return campaignService.upload(campaign.campaignId(), "명단.csv", csv.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void mailActions_recordOnce() {
        AdminContext.login(adminId);
        MailTemplateDetailResponseVo template = createTemplate();
        mailAdminService.updateTemplate(template.templateCode(), new MailTemplateUpdateRequestVo(
                "{v1}님 안내", "<p>{v1} 바뀐 본문</p>", template.version(), null, null));
        // 저장한 지 지난 버전은 실패하고 기록이 없다
        assertThatThrownBy(() -> mailAdminService.updateTemplate(template.templateCode(),
                new MailTemplateUpdateRequestVo("{v1}", "<p>{v1}</p>", template.version(), null, null)));
        MailCampaignDetailResponseVo draft = uploadedCampaign(template);
        campaignService.send(draft.campaignId(), new MailCampaignSendRequestVo(draft.version(), 2));
        willThrow(new MailSendException("x")).given(mailSender).send(any(MimeMessage.class));
        dispatcher.dispatch();
        willDoNothing().given(mailSender).send(any(MimeMessage.class));
        campaignService.resendFailed(draft.campaignId());
        dispatcher.dispatch();
        campaignService.delete(draft.campaignId());
        mailAdminService.deleteTemplate(template.templateCode());

        assertThat(audits()).extracting(row -> row.get("audit_action") + "|" + row.get("target_name") + "|"
                + row.get("audit_detail")).containsExactly(
                "TEMPLATE_CREATE|" + marker + " 안내|null",
                "TEMPLATE_UPDATE|" + marker + " 안내|제목, 본문",
                "MAIL_SEND|" + marker + " 발송|2명에게 발송",
                "MAIL_RESEND_FAILED|" + marker + " 발송|2명에게 다시 발송",
                "CAMPAIGN_DELETE|" + marker + " 발송|null",
                "TEMPLATE_DELETE|" + marker + " 안내|null");
    }

    @Test
    void excludedFile_recordsEveryDownload_andFailsWithoutRecord() {
        AdminContext.login(adminId);
        MailCampaignDetailResponseVo campaign = uploadedCampaign(createTemplate());
        campaignService.upload(campaign.campaignId(), "명단.csv",
                "이메일,이름,담당자\n틀린주소,가,박\na@example.com,나,박\n".getBytes(StandardCharsets.UTF_8));
        jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", adminId);

        campaignService.excludedFile(campaign.campaignId());
        campaignService.excludedFile(campaign.campaignId());

        assertThat(audits()).hasSize(2).allSatisfy(row -> {
            assertThat(row.get("audit_action")).isEqualTo("MAIL_EXCEL_DOWNLOAD");
            assertThat(row.get("target_name")).isEqualTo(marker + " 발송");
            assertThat(row.get("audit_detail")).isEqualTo("확인 필요한 명단 1건");
        });
        // 운영자를 모르면 기록할 수 없어 파일도 주지 않는다
        AdminContext.clear();
        assertThatThrownBy(() -> campaignService.excludedFile(campaign.campaignId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void whenRecordFails_actionIsRolledBack() {
        // 운영자를 모르면 기록이 실패하고 템플릿도 저장되지 않는다
        assertThatThrownBy(this::createTemplate).isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tb_mail_template WHERE template_name = ?", Long.class,
                marker + " 안내")).isZero();
    }

    @Test
    void dailyLimit_changeAppliesToSendImmediately_andIsRecorded() throws Exception {
        AdminContext.login(adminId);
        MailCampaignDetailResponseVo draft = uploadedCampaign(createTemplate());
        jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", adminId);
        jdbc.update("UPDATE tb_system_setting SET setting_value = '400' WHERE setting_key = 'MAIL_DAILY_LIMIT'");

        send(put("/api/admin/settings/MAIL_DAILY_LIMIT"), "{\"value\":\"1\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.settingValue").value("1"))
                .andExpect(jsonPath("$.data.updatedByName").value(marker + "운영"));
        // 같은 값은 바꾼 것이 아니라 기록하지 않는다
        send(put("/api/admin/settings/MAIL_DAILY_LIMIT"), "{\"value\":\"1\"}").andExpect(status().isOk());
        AdminContext.login(adminId);
        assertThatThrownBy(() -> campaignService.send(draft.campaignId(),
                new MailCampaignSendRequestVo(draft.version(), 2))).hasMessageContaining("명까지 보낼 수 있어요");

        assertThat(audits()).singleElement().satisfies(row -> {
            assertThat(row.get("audit_action")).isEqualTo("SETTING_CHANGE");
            assertThat(row.get("target_name")).isEqualTo("하루 메일 발송 한도");
            assertThat(row.get("audit_detail")).isEqualTo("400 → 1");
        });
    }

    @Test
    void settings_rejectOutOfRangeUnknownKeyAndOwner() throws Exception {
        for (String value : List.of("0", "2001", "-1", "1.5", "abc", "")) {
            send(put("/api/admin/settings/MAIL_DAILY_LIMIT"), "{\"value\":\"%s\"}".formatted(value))
                    .andExpect(status().isBadRequest());
        }
        send(put("/api/admin/settings/NOPE"), "{\"value\":\"1\"}").andExpect(status().isNotFound());
        assertThat(audits()).isEmpty();

        Long ownerId = userService.createOwnerWithPassword(UUID.randomUUID() + "@test.com", "OwnerPass1!", marker)
                .userId();
        userIds.add(ownerId);
        Cookie owner = cookie(ownerId, UserRole.OWNER);
        mockMvc.perform(get("/api/admin/settings").cookie(owner)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/audits").cookie(owner)).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/settings/MAIL_DAILY_LIMIT").with(csrf()).cookie(owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"1\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/settings").cookie(admin))
                .andExpect(jsonPath("$.data[2].settingKey").value("MAIL_DAILY_LIMIT"))
                .andExpect(jsonPath("$.data[2].settingName").value("하루 메일 발송 한도"));
    }

    private void insertAudit(String action, String target, int daysAgo) {
        jdbc.update("INSERT INTO tb_admin_audit_log (admin_user_id, audit_action, target_name, client_ip, created_at) "
                + "VALUES (?, ?, ?, '211.36.10.20', now() - make_interval(days => ?))", adminId, action, target,
                daysAgo);
    }

    private ResultActions list(String query, Object... variables) throws Exception {
        return mockMvc.perform(get("/api/admin/audits?" + query, variables).cookie(admin))
                .andExpect(status().isOk());
    }

    @Test
    void list_filtersSearchesPagesAndMasksIp() throws Exception {
        insertAudit("ACCOUNT_SUSPEND", marker + " 50%할인", 0);
        insertAudit("TEMPLATE_CREATE", marker + " a_b", 0);
        insertAudit("TEMPLATE_CREATE", marker + " axb", 40);
        for (int i = 0; i < 20; i++) {
            insertAudit("SETTING_CHANGE", marker + " 설정", 0);
        }

        // 운영자 이름으로 찾으면 전부, 대상의 %·_는 글자 그대로 찾는다
        list("q={q}", marker + "운영")
                .andExpect(jsonPath("$.data.counts.all").value(23))
                .andExpect(jsonPath("$.data.counts.account").value(1))
                .andExpect(jsonPath("$.data.counts.mail").value(2))
                .andExpect(jsonPath("$.data.counts.notice").value(0))
                .andExpect(jsonPath("$.data.counts.setting").value(20))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.items.length()").value(20));
        list("q={q}&page=1", marker + "운영").andExpect(jsonPath("$.data.items.length()").value(3));
        list("q={q}", "%할인").andExpect(jsonPath("$.data.counts.all").value(1));
        list("q={q}", marker + " a_b").andExpect(jsonPath("$.data.counts.all").value(1));
        LocalDate today = LocalDate.now(ClockConfig.SERVICE_ZONE);
        // 묶음 필터는 건수에 걸리지 않고, 기간은 걸린다
        list("q={q}&type=MAIL&from={from}&to={to}", marker, today.minusDays(29), today)
                .andExpect(jsonPath("$.data.counts.all").value(22))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.items[0].actionLabel").value("템플릿 등록"))
                .andExpect(jsonPath("$.data.items[0].adminName").value(marker + "운영"))
                .andExpect(jsonPath("$.data.items[0].detail").isEmpty())
                .andExpect(jsonPath("$.data.items[0].maskedIp").value("211.36.**.**"));
        list("q={q}&type=NOTICE", marker)
                .andExpect(jsonPath("$.data.totalCount").value(0))
                .andExpect(jsonPath("$.data.items.length()").value(0));
        mockMvc.perform(get("/api/admin/audits?type=NOPE").cookie(admin)).andExpect(status().isBadRequest());
    }
}
