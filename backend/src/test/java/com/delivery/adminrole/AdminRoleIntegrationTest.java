package com.delivery.adminrole;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.AnyAdmin;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.adminrole.service.AdminStaffService;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.adminrole.vo.AdminRoleSaveRequestVo;
import com.delivery.adminrole.vo.AdminStaffRegisterRequestVo;
import com.delivery.auth.service.PasswordSetupMailer;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.support.AdminContext;
import com.delivery.support.AdminQueryIntegrationSupport;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import com.delivery.user.vo.OwnerContactVo;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.net.URI;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 운영자 권한(ADR 0037). 모두 롤백돼 기존 계정·권한·메뉴는 바뀌지 않는다.
 */
@SpringBootTest(properties = "spring.mail.password=test-only")
@Tag(TestTags.INTEGRATION)
class AdminRoleIntegrationTest extends AdminQueryIntegrationSupport {

    @Autowired
    private AdminRoleService roleService;
    @Autowired
    private AdminStaffService staffService;
    @Autowired
    private PasswordSetupMailer passwordSetupMailer;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;
    @MockitoBean
    private JavaMailSender mailSender;

    private Long master;

    @BeforeEach
    void setUp() {
        given(mailSender.createMimeMessage()).willAnswer(i -> new MimeMessage((Session) null));
        master = admin(masterRole(), "마스터");
    }

    @AfterEach
    void tearDown() {
        AdminContext.clear();
    }

    private Long masterRole() {
        return roleService.masterRoleId();
    }

    private Long role(String suffix, int level, AdminMenu... menus) {
        Long roleId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_admin_role (role_name, role_level) VALUES (?, ?) RETURNING admin_role_id",
                Long.class, marker + suffix, level);
        for (AdminMenu menu : menus) {
            jdbcTemplate.update("INSERT INTO tb_admin_role_menu (admin_role_id, menu_code) VALUES (?, ?)", roleId,
                    menu.name());
        }
        return roleId;
    }

    /** 비밀번호까지 정한 이용 중 운영자. */
    private Long admin(Long roleId, String name) {
        Long id = userService.createInvitedAdmin(UUID.randomUUID() + "@admin.test", marker + name, roleId);
        entityManager.flush();
        jdbcTemplate.update("UPDATE tb_user SET user_password = ? WHERE user_id = ?",
                passwordEncoder.encode("AdminPass1!"), id);
        entityManager.clear();
        return id;
    }

    private Cookie as(Long adminId) {
        return cookie(adminId, UserRole.ADMIN);
    }

    private static void assertCode(Runnable action, ErrorCode code) {
        assertThatThrownBy(action::run).isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(code);
    }

    @Test
    void everyAdminApi_isMarked() {
        List<HandlerMethod> unmarked = handlerMapping.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getKey().getPatternValues().stream().anyMatch(p -> p.startsWith("/api/admin")))
                .map(entry -> entry.getValue())
                .filter(method -> !marked(method.getMethod()) && !marked(method.getBeanType()))
                .toList();

        assertThat(unmarked).isEmpty();
    }

    private static boolean marked(java.lang.reflect.AnnotatedElement element) {
        return AnnotatedElementUtils.hasAnnotation(element, RequireMenu.class)
                || AnnotatedElementUtils.hasAnnotation(element, AnyAdmin.class);
    }

    @Test
    void menuNotGranted_403_andRemovingAppliesToSameToken() throws Exception {
        Long roleId = role("a", 3, AdminMenu.NOTICE);
        Cookie access = as(admin(roleId, "일반"));

        fetch(access, "/api/admin/notices").andExpect(status().isOk());
        for (String url : List.of("/api/admin/orders", "/api/admin/owners", "/api/admin/stores", "/api/admin/logins",
                "/api/admin/audits", "/api/admin/codes", "/api/admin/mail/templates", "/api/admin/mail/campaigns",
                "/api/admin/settings", "/api/admin/otp", "/api/admin/staff", "/api/admin/roles",
                "/api/admin/menus")) {
            fetch(access, url).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("MENU_FORBIDDEN"));
        }
        fetch(access, "/api/admin/me/menus").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groups.length()").value(1))
                .andExpect(jsonPath("$.data.groups[0].menus[0].menuCode").value("NOTICE"));

        jdbcTemplate.update("DELETE FROM tb_admin_role_menu WHERE admin_role_id = ?", roleId);
        fetch(access, "/api/admin/notices").andExpect(status().isForbidden());
    }

    @Test
    void hiddenMenu_forbiddenEvenForMaster() throws Exception {
        fetch(as(master), "/api/admin/orders").andExpect(status().isOk());

        jdbcTemplate.update("UPDATE tb_admin_menu SET use_yn = 'N' WHERE menu_code = 'ORDER'");

        fetch(as(master), "/api/admin/orders").andExpect(status().isForbidden());
    }

    @Test
    void masterOnlyMenuRows_areIgnoredForOtherRoles() throws Exception {
        Long id = admin(role("a", 2, AdminMenu.SETTING, AdminMenu.STAFF), "일반");

        fetch(as(id), "/api/admin/settings").andExpect(status().isForbidden());
        fetch(as(id), "/api/admin/menus").andExpect(status().isForbidden());
        fetch(as(id), "/api/admin/roles").andExpect(status().isOk());
    }

    @Test
    void twistedPaths_doNotReachData() throws Exception {
        Cookie access = as(admin(role("a", 3, AdminMenu.NOTICE), "일반"));
        entityManager.flush();

        for (String url : List.of("/api/admin/orders/", "/API/ADMIN/ORDERS", "/api/Admin/orders",
                "/api/admin/%6Frders", "/api/%61dmin/orders", "/api//admin/orders", "/api/admin/orders;a=1",
                "/api/admin/notices/../orders", "/api/admin/orders.json")) {
            int code = mockMvc.perform(get(URI.create(url)).cookie(access)).andReturn().getResponse().getStatus();
            assertThat(code).as(url).isGreaterThanOrEqualTo(400);
        }
        mockMvc.perform(request(HttpMethod.HEAD, "/api/admin/orders").cookie(access))
                .andExpect(status().isForbidden());
        assertThat(mockMvc.perform(request(HttpMethod.OPTIONS, "/api/admin/orders").cookie(access)).andReturn()
                .getResponse().getContentAsString()).isEmpty();
    }

    @Test
    void invitedOrSuspendedAdmin_cannotUseAnyApi() throws Exception {
        Long invited = userService.createInvitedAdmin(UUID.randomUUID() + "@admin.test", marker, masterRole());
        fetch(as(invited), "/api/admin/me/menus").andExpect(status().isForbidden());

        Long suspended = admin(masterRole(), "정지");
        jdbcTemplate.update("UPDATE tb_user SET user_status = 'SUSPENDED' WHERE user_id = ?", suspended);
        fetch(as(suspended), "/api/admin/me/menus").andExpect(status().isUnauthorized());
    }

    @Test
    void roleRules() {
        Long actorRole = role("actor", 3, AdminMenu.STAFF, AdminMenu.NOTICE);
        Long actor = admin(actorRole, "관리");
        Long lower = role("low", 4, AdminMenu.NOTICE, AdminMenu.AUDIT);
        AdminContext.login(actor);

        // 마스터 전용·없는 메뉴
        assertCode(() -> roleService.createRole(master, save("x", 4, AdminMenu.SETTING)), ErrorCode.INVALID_INPUT);
        // 내 레벨 이상
        assertCode(() -> roleService.createRole(actor, save("x", 3, AdminMenu.NOTICE)), ErrorCode.FORBIDDEN);
        // 내가 못 쓰는 메뉴
        assertCode(() -> roleService.createRole(actor, save("x", 4, AdminMenu.AUDIT)), ErrorCode.FORBIDDEN);
        assertCode(() -> roleService.updateRole(actor, lower, save("low", 4, AdminMenu.NOTICE)),
                ErrorCode.FORBIDDEN);
        assertCode(() -> roleService.updateRole(actor, lower, save("low", 3, AdminMenu.NOTICE, AdminMenu.AUDIT)),
                ErrorCode.FORBIDDEN);
        // 위에서 준 AUDIT은 그대로 두면 고칠 수 있다
        roleService.updateRole(actor, lower, save("low", 5, AdminMenu.NOTICE, AdminMenu.AUDIT, AdminMenu.STAFF));
        // 같은 권한은 보기만, 마스터는 보이지 않음
        assertCode(() -> roleService.updateRole(actor, actorRole, save("actor", 4, AdminMenu.NOTICE)),
                ErrorCode.FORBIDDEN);
        assertCode(() -> roleService.deleteRole(actor, masterRole()), ErrorCode.NOT_FOUND);
        assertCode(() -> roleService.updateRole(master, masterRole(), save("m", 2, AdminMenu.NOTICE)),
                ErrorCode.FORBIDDEN);
        assertCode(() -> roleService.deleteRole(master, masterRole()), ErrorCode.FORBIDDEN);
        // 쓰는 권한, 이름 중복
        assertCode(() -> roleService.deleteRole(master, actorRole), ErrorCode.ROLE_IN_USE);
        assertCode(() -> roleService.createRole(master, save("actor", 4, AdminMenu.NOTICE)),
                ErrorCode.ROLE_NAME_DUPLICATED);
    }

    private AdminRoleSaveRequestVo save(String suffix, int level, AdminMenu... menus) {
        return new AdminRoleSaveRequestVo(marker + suffix, level, Set.of(menus));
    }

    @Test
    void staffRules() {
        Long actorRole = role("actor", 3, AdminMenu.STAFF, AdminMenu.NOTICE);
        Long actor = admin(actorRole, "관리");
        Long same = admin(actorRole, "동료");
        Long lowerRole = role("low", 4, AdminMenu.NOTICE);
        Long lower = admin(lowerRole, "아래");
        Long stronger = role("lowx", 4, AdminMenu.AUDIT);
        Long peerRole = role("peer", 3, AdminMenu.NOTICE);
        AdminContext.login(actor);

        assertCode(() -> staffService.changeRole(actor, actor, lowerRole), ErrorCode.FORBIDDEN);
        assertCode(() -> staffService.suspend(actor, actor), ErrorCode.FORBIDDEN);
        assertCode(() -> staffService.prepareSetupLink(actor, actor), ErrorCode.FORBIDDEN);
        assertCode(() -> staffService.suspend(actor, same), ErrorCode.FORBIDDEN);
        assertCode(() -> staffService.suspend(actor, master), ErrorCode.NOT_FOUND);
        // 내 레벨 이상으로 올리기, 안 보이는 권한, 내가 못 쓰는 메뉴가 있는 권한
        assertCode(() -> staffService.changeRole(actor, lower, actorRole), ErrorCode.FORBIDDEN);
        assertCode(() -> staffService.changeRole(actor, lower, peerRole), ErrorCode.NOT_FOUND);
        assertCode(() -> staffService.changeRole(actor, lower, stronger), ErrorCode.FORBIDDEN);
        assertCode(() -> staffService.register(actor, registration(stronger)), ErrorCode.FORBIDDEN);
        assertCode(() -> staffService.register(actor, registration(actorRole)), ErrorCode.FORBIDDEN);
        // 마스터는 다른 마스터도 바꾼다
        AdminContext.login(master);
        Long secondMaster = admin(masterRole(), "마스터둘");
        staffService.changeRole(master, secondMaster, lowerRole);

        // STAFF를 뺀 뒤에는 서비스 안의 재확인이 막는다
        jdbcTemplate.update("DELETE FROM tb_admin_role_menu WHERE admin_role_id = ? AND menu_code = 'STAFF'",
                actorRole);
        AdminContext.login(actor);
        assertCode(() -> staffService.suspend(actor, lower), ErrorCode.MENU_FORBIDDEN);
    }

    private AdminStaffRegisterRequestVo registration(Long roleId) {
        return new AdminStaffRegisterRequestVo(marker + "신규", UUID.randomUUID() + "@admin.test", roleId);
    }

    @Test
    void register_sendsAdminSetupPath_andInvitedCannotLogin() {
        AdminContext.login(master);
        OwnerContactVo contact = staffService.register(master, registration(role("low", 4, AdminMenu.NOTICE)));
        willThrow(new MailSendException("test")).given(mailSender).send(any(MimeMessage.class));

        String url = passwordSetupMailer.send(contact.userId(), contact.userName(), contact.userEmail(),
                UserRole.ADMIN).setupUrl();

        assertThat(url != null && url.contains("/admin/password/setup?token=")).isTrue();
        assertThat(userService.findCredentialById(contact.userId())).isEmpty();
    }

    @Test
    void ownerAndStaffApis_cannotTouchEachOther() throws Exception {
        Long ownerId = createOwner(marker + "사장");
        Long target = admin(role("low", 4, AdminMenu.NOTICE), "아래");
        Cookie access = as(master);
        entityManager.flush();

        for (String url : List.of("/api/admin/users/%d/suspend", "/api/admin/users/%d/activate")) {
            mockMvc.perform(post(url.formatted(target)).with(csrf()).cookie(access))
                    .andExpect(status().isNotFound());
        }
        fetch(access, "/api/admin/owners/{id}", target).andExpect(status().isNotFound());
        fetch(access, "/api/admin/staff/{id}", ownerId).andExpect(status().isNotFound());
        for (String action : List.of("suspend", "activate")) {
            mockMvc.perform(post("/api/admin/staff/{id}/" + action, ownerId).with(csrf()).cookie(access))
                    .andExpect(status().isNotFound());
        }
        mockMvc.perform(put("/api/admin/staff/{id}/role", ownerId).with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roleId\":" + masterRole() + "}"))
                .andExpect(status().isNotFound());
        AdminContext.login(master);
        assertCode(() -> staffService.prepareSetupLink(master, ownerId), ErrorCode.NOT_FOUND);
        assertCode(() -> userService.requireActiveOwnerContact(target), ErrorCode.NOT_FOUND);
    }

    @Test
    void visibility_isAppliedToListsCountsAndHistories() throws Exception {
        Long actorRole = role("actor", 2, AdminMenu.STAFF, AdminMenu.AUDIT, AdminMenu.LOGIN_HISTORY,
                AdminMenu.MAIL, AdminMenu.NOTICE);
        Long actor = admin(actorRole, "본인");
        Long peerRole = role("peer", 2, AdminMenu.NOTICE);
        Long peer = admin(peerRole, "동급");
        Long lower = admin(role("low", 3, AdminMenu.NOTICE), "아래");
        Long higher = admin(masterRole(), "위");
        for (Long id : List.of(actor, peer, lower, higher)) {
            audit(id, null);
            jdbcTemplate.update("INSERT INTO tb_user_login_history (user_id, login_type, success_yn, client_ip) "
                    + "VALUES (?, 'EMAIL', 'Y', '203.0.113.1')", id);
            jdbcTemplate.update("INSERT INTO tb_mail_send_history (template_code, user_id, recipient_email_enc, "
                    + "success_yn, sent_at) SELECT 'ADMIN_PASSWORD_SETUP', user_id, user_email_enc, 'Y', now() "
                    + "FROM tb_user WHERE user_id = ?", id);
            jdbcTemplate.update("INSERT INTO tb_notice (notice_type, notice_audience, notice_title, body_html, "
                    + "starts_at, ends_at, popup_yn, important_yn, created_by_user_id) VALUES ('NOTICE', 'OWNER', ?, '<p>a</p>', now(), now() + interval '1 day', 'N', 'N', ?)",
                    marker, id);
        }
        audit(actor, peer);
        audit(actor, higher);
        audit(actor, lower);
        Cookie access = as(actor);

        fetch(access, "/api/admin/staff?q={q}", marker)
                .andExpect(jsonPath("$.data.counts.all").value(2))
                .andExpect(jsonPath("$.data.counts.active").value(2))
                .andExpect(jsonPath("$.data.totalCount").value(2))
                .andExpect(jsonPath("$.data.items[0].self").value(true))
                .andExpect(jsonPath("$.data.items[0].editable").value(false))
                .andExpect(jsonPath("$.data.items[1].userId").value(lower))
                .andExpect(jsonPath("$.data.items[1].editable").value(true));
        fetch(access, "/api/admin/staff?roleId={r}", peerRole).andExpect(jsonPath("$.data.counts.all").value(0));
        for (Long hidden : List.of(peer, higher)) {
            fetch(access, "/api/admin/staff/{id}", hidden).andExpect(status().isNotFound());
            mockMvc.perform(post("/api/admin/staff/{id}/suspend", hidden).with(csrf()).cookie(access))
                    .andExpect(status().isNotFound());
        }
        fetch(access, "/api/admin/roles")
                .andExpect(jsonPath("$.data.roles[?(@.roleId == %d)]".formatted(peerRole)).isEmpty())
                .andExpect(jsonPath("$.data.roles[?(@.master == true)]").isEmpty());
        mockMvc.perform(delete("/api/admin/roles/{id}", peerRole).with(csrf()).cookie(access))
                .andExpect(status().isNotFound());
        // 본인·아래의 기록 2건 + 본인이 아래를 대상으로 한 1건
        fetch(access, "/api/admin/audits?q={q}", marker).andExpect(jsonPath("$.data.counts.all").value(3))
                .andExpect(jsonPath("$.data.totalCount").value(3))
                .andExpect(jsonPath("$.data.items.length()").value(3));
        fetch(access, "/api/admin/logins?q={q}", marker).andExpect(jsonPath("$.data.counts.all").value(2))
                .andExpect(jsonPath("$.data.items.length()").value(2));
        fetch(access, "/api/admin/mail/histories?q={q}", marker).andExpect(jsonPath("$.data.counts.all").value(2))
                .andExpect(jsonPath("$.data.items.length()").value(2));
        fetch(access, "/api/admin/notices")
                .andExpect(jsonPath("$.data.items[?(@.noticeTitle == '%s' && @.authorName != '운영자')]"
                        .formatted(marker), org.hamcrest.Matchers.hasSize(2)));
        fetch(as(higher), "/api/admin/staff?q={q}", marker).andExpect(jsonPath("$.data.counts.all").value(5));
    }

    private void audit(Long actorId, Long targetId) {
        jdbcTemplate.update("INSERT INTO tb_admin_audit_log (admin_user_id, audit_action, target_name, client_ip, "
                + "target_user_id) VALUES (?, 'ACCOUNT_SUSPEND', ?, '203.0.113.1', ?)", actorId, marker, targetId);
    }

    @Test
    void adminSetupTemplate_onlyMasterCanEdit() throws Exception {
        Cookie access = as(admin(role("mail", 3, AdminMenu.MAIL), "메일"));
        entityManager.flush();

        mockMvc.perform(put("/api/admin/mail/templates/ADMIN_PASSWORD_SETUP").with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"a\",\"bodyHtml\":\"<p>a</p>\",\"version\":0}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void menuAdmin_isMasterOnly_andFixedMenusStay() throws Exception {
        entityManager.flush();
        mockMvc.perform(patch("/api/admin/menus/SETTING").with(csrf()).cookie(as(master))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"used\":false}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/admin/menus/ORDER").with(csrf())
                        .cookie(as(admin(role("s", 2, AdminMenu.STAFF), "관리")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"used\":false}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void otpOn_appliesToNonMasterAdmin() throws Exception {
        String email = UUID.randomUUID() + "@admin.test";
        Long id = userService.createInvitedAdmin(email, marker, role("low", 4, AdminMenu.NOTICE));
        entityManager.flush();
        jdbcTemplate.update("UPDATE tb_user SET user_password = ? WHERE user_id = ?",
                passwordEncoder.encode("AdminPass1!"), id);
        jdbcTemplate.update("UPDATE tb_system_setting SET setting_value = 'Y' "
                + "WHERE setting_key = 'ADMIN_OTP_ENABLED'");
        entityManager.clear();

        mockMvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"AdminPass1!\"}".formatted(email)))
                .andExpect(jsonPath("$.data.otpStep").value("SETUP"));
    }
}
