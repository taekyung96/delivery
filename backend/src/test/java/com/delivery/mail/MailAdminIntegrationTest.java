package com.delivery.mail;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.global.config.ClockConfig;
import com.delivery.support.AdminContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import com.delivery.global.exception.BusinessException;
import com.delivery.mail.service.MailAdminService;
import com.delivery.mail.vo.MailHistoryListResponseVo;
import com.delivery.mail.vo.MailPreviewRequestVo;
import com.delivery.mail.vo.MailTemplateDetailResponseVo;
import com.delivery.mail.vo.MailTemplateUpdateRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.service.UserService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

/**
 * 메일 관리 서비스를 실제 DB로 확인한다. 메일 서버는 대역이고, 변경은 모두 롤백한다.
 */
@SpringBootTest(properties = "spring.mail.password=test-only")
@Transactional
@Tag(TestTags.INTEGRATION)
class MailAdminIntegrationTest {

    private static final String CODE = "OWNER_PASSWORD_SETUP";

    @Autowired
    private MailAdminService mailAdminService;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private JavaMailSender mailSender;

    /** 작업 기록이 남는 메서드를 직접 부르므로 로그인한 운영자를 둔다. */
    @BeforeEach
    void loginAdmin() {
        String email = UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        AdminContext.login(userService.findCredentialByEmail(email).orElseThrow().userId());
    }

    @AfterEach
    void clearAdmin() {
        AdminContext.clear();
    }

    /** V12가 넣은 본문은 저장 검사를 통과하고, 다시 저장해도 그대로다. */
    @Test
    void migratedTemplate_passesValidationUnchanged() {
        jdbcTemplate.update("UPDATE tb_mail_template SET version = 0 WHERE template_code = ?", CODE);
        String migrated = jdbcTemplate.queryForObject(
                "SELECT body_html FROM tb_mail_template WHERE template_code = ?", String.class, CODE);
        MailTemplateDetailResponseVo before = mailAdminService.getTemplate(CODE);

        MailTemplateDetailResponseVo after = mailAdminService.updateTemplate(CODE,
                new MailTemplateUpdateRequestVo(before.subject(), before.bodyHtml(), before.version(), null, null));

        assertThat(after.bodyHtml()).isEqualTo(migrated);
    }

    @Test
    void update_staleVersion_isRejected() {
        MailTemplateDetailResponseVo template = mailAdminService.getTemplate(CODE);
        assertThatThrownBy(() -> mailAdminService.updateTemplate(CODE, new MailTemplateUpdateRequestVo(
                template.subject(), template.bodyHtml(), template.version() + 1, null, null)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("먼저 고쳤어요");
    }

    @Test
    void testSend_recordsTestHistory_andHistoriesSearchCountAndPeriod() {
        String tag = "메일태그" + UUID.randomUUID().toString().substring(0, 8);
        String email = UUID.randomUUID() + "@test.com";
        Long userId = userService.createOwnerWithPassword(email, "OwnerPass1!", tag).userId();
        given(mailSender.createMimeMessage()).willReturn(new MimeMessage(Session.getInstance(new Properties())));
        MailTemplateDetailResponseVo template = mailAdminService.getTemplate(CODE);

        boolean sent = mailAdminService.testSend(CODE,
                new MailPreviewRequestVo(template.subject(), template.bodyHtml(), null, null), userId).sent();

        assertThat(sent).isTrue();
        verify(mailSender).send(any(MimeMessage.class));
        // 40일 전 실패 이력 1건을 더 넣어 건수·기간을 구분한다
        jdbcTemplate.update("INSERT INTO tb_mail_send_history (template_code, user_id, recipient_email_enc, "
                + "success_yn, failure_reason, sent_at) SELECT template_code, user_id, recipient_email_enc, 'N', "
                + "'MailSendException', now() - interval '40 days' FROM tb_mail_send_history WHERE user_id = ?", userId);

        LocalDate today = LocalDate.now(ClockConfig.SERVICE_ZONE);
        MailHistoryListResponseVo all = mailAdminService.listHistories(new AdminScope(0L, 1, true), null, tag, null, null, 0);
        assertThat(all.counts().all()).isEqualTo(2);
        assertThat(all.counts().success()).isEqualTo(1);
        assertThat(all.counts().fail()).isEqualTo(1);
        assertThat(all.items().get(0).test()).isTrue();
        assertThat(all.items().get(0).maskedEmail()).contains("****").isNotEqualTo(email);
        assertThat(all.items().get(1).test()).isFalse();
        assertThat(mailAdminService.listHistories(new AdminScope(0L, 1, true), "FAIL", tag, today.minusDays(29), today, 0).items()).isEmpty();
        assertThat(mailAdminService.listHistories(new AdminScope(0L, 1, true), "FAIL", tag, today.minusDays(89), today, 0).totalCount()).isEqualTo(1);
        assertThat(mailAdminService.listHistories(new AdminScope(0L, 1, true), null, email, today.minusDays(6), today, 0).totalCount()).isEqualTo(1);
    }
}
