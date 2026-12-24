package com.delivery.auth;

import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.util.CryptoUtils;
import com.delivery.support.TestTags;
import com.delivery.user.service.UserService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 사장님 등록 → 비밀번호 설정 링크 메일 발송 → 설정 → 로그인까지 전체 흐름(D4·S6)을 실제 DB로 확인한다.
 * SMTP는 JavaMailSender를 Mockito로 대체해 실제 메일을 보내지 않는다.
 * spring.mail.password를 강제로 채워 메일 비활성화(D5) 분기 없이 항상 발송 코드 경로를 타게 하고,
 * app.mail.expose-setup-url-when-unsent은 강제로 꺼서 local 프로파일이 기본값이어도
 * "local이 아닌 환경"의 응답(설정 링크 노출 안 함)을 그대로 검증한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.mail.password=test-app-password",
        "app.mail.expose-setup-url-when-unsent=false"
})
@Tag(TestTags.INTEGRATION)
class PasswordSetupIntegrationTest {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CryptoProperties cryptoProperties;

    @MockitoBean
    private JavaMailSender mailSender;

    private final List<Long> createdUserIds = new ArrayList<>();

    @BeforeEach
    void stubMimeMessage() {
        when(mailSender.createMimeMessage())
                .thenAnswer(invocation -> new MimeMessage(Session.getInstance(new Properties())));
    }

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            jdbcTemplate.update("DELETE FROM tb_mail_send_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_password_setup_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_login_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private String registerAdmin() {
        String email = "setup-admin-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(email, "AdminSetup1!");
        Long adminId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email));
        createdUserIds.add(adminId);
        jdbcTemplate.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_id = ?", adminId);
        return email;
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn();
    }

    private Cookie cookie(MvcResult result, String name) {
        Cookie cookie = result.getResponse().getCookie(name);
        assertThat(cookie).as(name + " 쿠키").isNotNull();
        return cookie;
    }

    private Cookie adminAccess() throws Exception {
        String adminEmail = registerAdmin();
        return cookie(login(adminEmail, "AdminSetup1!"), "ACCESS_TOKEN");
    }

    private MvcResult registerOwner(Cookie adminAccess, String email, String userName) throws Exception {
        return mockMvc.perform(post("/api/admin/owners").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(adminAccess)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"userName\":\"%s\"}".formatted(email, userName)))
                .andReturn();
    }

    private Long ownerIdByEmail(String email) {
        Long ownerId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email));
        createdUserIds.add(ownerId);
        return ownerId;
    }

    private MvcResult passwordSetup(String rawToken, String newPassword) throws Exception {
        return mockMvc.perform(post("/api/auth/password-setup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"%s\",\"newPassword\":\"%s\"}".formatted(rawToken, newPassword)))
                .andReturn();
    }

    /** text/plain·text/html 파트(중첩 multipart 포함)를 모두 뒤져 setupUrl의 토큰(원문)을 꺼낸다. */
    private String extractToken(MimeMessage message) throws Exception {
        String found = findToken(message.getContent());
        if (found == null) {
            throw new AssertionError("메일 본문에서 setupUrl 토큰을 찾지 못했어요");
        }
        return found;
    }

    private String findToken(Object content) throws Exception {
        if (content instanceof String text) {
            Matcher matcher = TOKEN_PATTERN.matcher(text);
            return matcher.find() ? matcher.group(1) : null;
        }
        if (content instanceof MimeMultipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                String token = findToken(multipart.getBodyPart(i).getContent());
                if (token != null) {
                    return token;
                }
            }
        }
        return null;
    }

    @Test
    void registerOwner_sendsMail_tokenHashedOnly_historySuccessEncrypted() throws Exception {
        Cookie adminAccess = adminAccess();
        String email = "setup-owner-" + UUID.randomUUID() + "@test.com";

        MvcResult result = registerOwner(adminAccess, email, "설정테스트사장님");

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(result.getResponse().getContentAsString())
                .contains("\"mailSent\":true")
                .doesNotContain("setupUrl");
        Long ownerId = ownerIdByEmail(email);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        assertThat(sent.getAllRecipients()[0].toString()).isEqualToIgnoringCase(email);
        assertThat(sent.getSubject()).contains("설정테스트사장님");

        String rawToken = extractToken(sent);
        String tokenHash = jdbcTemplate.queryForObject(
                "SELECT token_hash FROM tb_password_setup_token WHERE user_id = ?", String.class, ownerId);
        assertThat(tokenHash).isEqualTo(CryptoUtils.sha256Hex(rawToken)).isNotEqualTo(rawToken);

        Map<String, Object> history = jdbcTemplate.queryForMap(
                "SELECT success_yn, recipient_email_enc FROM tb_mail_send_history WHERE user_id = ?", ownerId);
        assertThat(history.get("success_yn")).isEqualTo("Y");
        String decryptedRecipient = CryptoUtils.decrypt(
                (String) history.get("recipient_email_enc"), cryptoProperties.encryptSecretKey());
        assertThat(decryptedRecipient).isEqualToIgnoringCase(email);
        assertThat((String) history.get("recipient_email_enc")).isNotEqualTo(email);
    }

    @Test
    void setupFlow_getValidate_postSetup_login_thenReuseRejected() throws Exception {
        Cookie adminAccess = adminAccess();
        String email = "setup-flow-" + UUID.randomUUID() + "@test.com";
        registerOwner(adminAccess, email, "플로우사장님");
        ownerIdByEmail(email);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        String rawToken = extractToken(captor.getValue());

        MvcResult infoResult = mockMvc.perform(get("/api/auth/password-setup/" + rawToken)).andReturn();
        assertThat(infoResult.getResponse().getStatus()).isEqualTo(200);
        assertThat(infoResult.getResponse().getContentAsString()).contains("플로우사장님");

        MvcResult setupResult = passwordSetup(rawToken, "SetupOk1!Aa");
        assertThat(setupResult.getResponse().getStatus()).isEqualTo(200);
        assertThat(setupResult.getResponse().getContentAsString()).contains("플로우사장님");
        // 로그인시키지 않는다 — 토큰 쿠키를 내려주지 않는다
        assertThat(setupResult.getResponse().getCookie("ACCESS_TOKEN")).isNull();

        MvcResult loginResult = login(email, "SetupOk1!Aa");
        assertThat(loginResult.getResponse().getStatus()).isEqualTo(200);

        MvcResult reuse = passwordSetup(rawToken, "AnotherOk1!Bb");
        assertThat(reuse.getResponse().getStatus()).isEqualTo(400);
        assertThat(reuse.getResponse().getContentAsString()).contains("INVALID_SETUP_TOKEN");
    }

    @Test
    void expiredLink_rejected() throws Exception {
        Cookie adminAccess = adminAccess();
        String email = "setup-expired-" + UUID.randomUUID() + "@test.com";
        registerOwner(adminAccess, email, "만료사장님");
        Long ownerId = ownerIdByEmail(email);
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        String rawToken = extractToken(captor.getValue());
        jdbcTemplate.update(
                "UPDATE tb_password_setup_token SET expires_at = now() - interval '1 minute' WHERE user_id = ?",
                ownerId);

        MvcResult result = passwordSetup(rawToken, "ExpiredOk1!Aa");

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("INVALID_SETUP_TOKEN");
    }

    @Test
    void reissue_invalidatesPreviousLink_newLinkWorks() throws Exception {
        Cookie adminAccess = adminAccess();
        String email = "setup-reissue-" + UUID.randomUUID() + "@test.com";
        registerOwner(adminAccess, email, "재발급사장님");
        Long ownerId = ownerIdByEmail(email);
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        String firstToken = extractToken(captor.getValue());

        MvcResult reissueResult = mockMvc.perform(
                        post("/api/admin/owners/" + ownerId + "/password-setup-link").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(adminAccess))
                .andReturn();
        assertThat(reissueResult.getResponse().getStatus()).isEqualTo(200);

        MvcResult oldLinkResult = passwordSetup(firstToken, "ReissueOk1!Aa");
        assertThat(oldLinkResult.getResponse().getStatus()).isEqualTo(400);
        assertThat(oldLinkResult.getResponse().getContentAsString()).contains("INVALID_SETUP_TOKEN");

        ArgumentCaptor<MimeMessage> captor2 = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(2)).send(captor2.capture());
        String newToken = extractToken(captor2.getValue());

        MvcResult newLinkResult = passwordSetup(newToken, "ReissueOk1!Aa");
        assertThat(newLinkResult.getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void smtpFailure_registrationStill200_mailSentFalse_historyFailureRecorded_setupUrlAbsent() throws Exception {
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(MimeMessage.class));
        Cookie adminAccess = adminAccess();
        String email = "setup-smtpfail-" + UUID.randomUUID() + "@test.com";

        MvcResult result = registerOwner(adminAccess, email, "실패사장님");

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("\"mailSent\":false").doesNotContain("setupUrl");
        Long ownerId = ownerIdByEmail(email);
        Map<String, Object> history = jdbcTemplate.queryForMap(
                "SELECT success_yn, failure_reason FROM tb_mail_send_history WHERE user_id = ?", ownerId);
        assertThat(history.get("success_yn")).isEqualTo("N");
        assertThat(history.get("failure_reason")).isEqualTo("MailSendException");
    }

    @Test
    void setupPolicy_weakPassword_rejected() throws Exception {
        Cookie adminAccess = adminAccess();
        String email = "setup-weak-" + UUID.randomUUID() + "@test.com";
        registerOwner(adminAccess, email, "약한비번사장님");
        ownerIdByEmail(email);
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        String rawToken = extractToken(captor.getValue());

        MvcResult result = passwordSetup(rawToken, "qwer1234");

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("PASSWORD_POLICY_VIOLATION");
    }

    @Test
    void setupPolicy_containsEmailLocalPart_rejected() throws Exception {
        Cookie adminAccess = adminAccess();
        String localPart = "ownerlocal" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        String email = localPart + "@test.com";
        registerOwner(adminAccess, email, "이메일포함사장님");
        ownerIdByEmail(email);
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        String rawToken = extractToken(captor.getValue());

        MvcResult result = passwordSetup(rawToken, localPart + "1!Aa");

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("PASSWORD_POLICY_VIOLATION");
    }

    @Test
    void reissue_suspendedOwner_rejected() throws Exception {
        Cookie adminAccess = adminAccess();
        String email = "setup-suspended-" + UUID.randomUUID() + "@test.com";
        registerOwner(adminAccess, email, "정지사장님");
        Long ownerId = ownerIdByEmail(email);
        mockMvc.perform(post("/api/admin/users/" + ownerId + "/suspend").with(csrf()).cookie(adminAccess));

        MvcResult result = mockMvc.perform(
                        post("/api/admin/owners/" + ownerId + "/password-setup-link").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(adminAccess))
                .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(403);
        assertThat(result.getResponse().getContentAsString()).contains("ACCOUNT_SUSPENDED");
    }

    @Test
    void reissue_nonOwnerTarget_rejected() throws Exception {
        Cookie adminAccess = adminAccess();
        Long customerId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_user (user_name, user_role) VALUES ('손님', 'CUSTOMER') RETURNING user_id", Long.class);
        createdUserIds.add(customerId);

        MvcResult result = mockMvc.perform(
                        post("/api/admin/owners/" + customerId + "/password-setup-link").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(adminAccess))
                .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(403);
        assertThat(result.getResponse().getContentAsString()).contains("FORBIDDEN");
    }
}
