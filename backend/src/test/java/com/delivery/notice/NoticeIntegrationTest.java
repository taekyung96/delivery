package com.delivery.notice;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.http.Cookie;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 공지·이벤트 API. 지금 시각은 2026-12-22 14:00(서울)로 고정한다. 만든 행은 테스트가 끝나면 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
// 시각을 고정한 컨텍스트는 다른 테스트가 못 쓰므로 바로 닫아 DB 연결을 돌려준다
@DirtiesContext
class NoticeIntegrationTest {

    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-12-22T14:00:00+09:00");

    @TestBean
    private Clock clock;

    static Clock clock() {
        return Clock.fixed(NOW.toInstant(), ZoneOffset.UTC);
    }

    @DynamicPropertySource
    static void fileProperties(DynamicPropertyRegistry registry) {
        registry.add("file.local-path",
                () -> System.getProperty("java.io.tmpdir") + "/delivery-test-upload-" + UUID.randomUUID());
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private final String marker = "it" + UUID.randomUUID().toString().substring(0, 8);
    private final List<Long> userIds = new ArrayList<>();
    /** 사진 연결을 끊는 테스트가 있어 올릴 때 따로 모은다. */
    private final Set<Long> imageGroupIds = new HashSet<>();
    private Long adminId;
    private Cookie admin;
    private Cookie owner;

    @BeforeEach
    void setUp() {
        String email = UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        adminId = userService.findCredentialByEmail(email).orElseThrow().userId();
        userIds.add(adminId);
        jdbc.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_id = ?", adminId);
        admin = cookie(adminId, UserRole.ADMIN);

        Long ownerId = userService.createOwnerWithPassword(UUID.randomUUID() + "@test.com", "OwnerPass1!", marker)
                .userId();
        userIds.add(ownerId);
        jdbc.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_id = ?", ownerId);
        owner = cookie(ownerId, UserRole.OWNER);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM tb_notice WHERE created_by_user_id = ?", adminId);
        for (Long groupId : imageGroupIds) {
            jdbc.update("DELETE FROM tb_attach_file WHERE attach_file_group_id = ?", groupId);
            jdbc.update("DELETE FROM tb_attach_file_group WHERE attach_file_group_id = ?", groupId);
        }
        for (Long userId : userIds) {
            jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbc.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_refresh_token WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    @Test
    void create_sanitizesBodyAndRecordsOnce() throws Exception {
        Map<String, Object> request = notice("새 공지", "OWNER", NOW, NOW.plusDays(2));
        request.put("bodyHtml", "<p onclick=\"x()\">안녕<script>alert(1)</script><img src=x onerror=alert(1)></p>"
                + "<p><a href=\"javascript:alert(1)\">나쁜</a> <a href=\"https://a.test\">좋은</a></p>");
        String key = UUID.randomUUID().toString();
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/admin/notices").with(csrf()).cookie(admin).header("Idempotency-Key", key)
                            .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                    .andExpect(status().isOk());
        }

        assertThat(jdbc.queryForList("SELECT body_html FROM tb_notice WHERE created_by_user_id = ?", String.class,
                adminId)).containsExactly("<p>안녕</p><p>나쁜 <a href=\"https://a.test\" target=\"_blank\" "
                + "rel=\"noopener noreferrer\">좋은</a></p>");
        assertThat(audits()).containsExactly("NOTICE_CREATE|" + marker + " 새 공지|사장님 · 2026-12-22 ~ 2026-12-24");
    }

    @Test
    void invalidRequests_areRejectedWithoutRecord() throws Exception {
        Map<String, Object> endsAtStart = notice("기간", "OWNER", NOW, NOW);
        Map<String, Object> noText = notice("빈 본문", "OWNER", NOW, NOW.plusDays(1));
        noText.put("bodyHtml", "<p><br></p>");
        Map<String, Object> longTitle = notice("가".repeat(101), "OWNER", NOW, NOW.plusDays(1));
        Map<String, Object> longBody = notice("긴 본문", "OWNER", NOW, NOW.plusDays(1));
        longBody.put("bodyHtml", "<p>" + "가".repeat(20000) + "</p>");
        Map<String, Object> badType = notice("종류", "OWNER", NOW, NOW.plusDays(1));
        badType.put("noticeType", "ETC");

        for (Map<String, Object> request : List.of(endsAtStart, noText, longTitle, longBody, badType)) {
            send(post("/api/admin/notices"), admin, json(request)).andExpect(status().isBadRequest());
        }
        send(get("/api/admin/notices").param("status", "WRONG"), admin, null).andExpect(status().isBadRequest());
        assertThat(audits()).isEmpty();
    }

    @Test
    void periodBoundaries_startIncludedEndExcluded() throws Exception {
        create(notice("지금 시작", "OWNER", NOW, NOW.plusDays(1)));
        create(notice("1초 뒤 시작", "OWNER", NOW.plusSeconds(1), NOW.plusDays(1)));
        create(notice("지금 끝", "OWNER", NOW.minusDays(1), NOW));
        create(notice("1초 뒤 끝", "OWNER", NOW.minusDays(1), NOW.plusSeconds(1)));

        assertThat(titles(ownerPopups(), "$.data[*]")).containsExactly("지금 시작", "1초 뒤 끝");
        String list = body(send(get("/api/owner/notices"), owner, null).andExpect(status().isOk()));
        assertThat(titles(list, "$.data.items[*]")).containsExactly("지금 시작", "1초 뒤 끝", "지금 끝");
        assertThat(JsonPath.<List<Boolean>>read(list, "$.data.items[?(@.noticeTitle == '" + marker + " 지금 끝')].ended"))
                .containsExactly(true);

        assertThat(adminTitles("ACTIVE")).containsExactly("지금 시작", "1초 뒤 끝");
        assertThat(adminTitles("SCHEDULED")).containsExactly("1초 뒤 시작");
        assertThat(adminTitles("ENDED")).containsExactly("지금 끝");
        // 게시 중 → 예정 → 종료
        assertThat(adminTitles(null)).containsExactly("지금 시작", "1초 뒤 끝", "1초 뒤 시작", "지금 끝");
    }

    @Test
    void audienceAndPopupFlag_decideWhatOwnerSees() throws Exception {
        create(notice("사장님", "OWNER", NOW.minusHours(3), NOW.plusDays(1)));
        create(notice("모두", "ALL", NOW.minusHours(2), NOW.plusDays(1)));
        create(notice("손님", "CUSTOMER", NOW.minusHours(1), NOW.plusDays(1)));
        Map<String, Object> noPopup = notice("모달 꺼짐", "OWNER", NOW, NOW.plusDays(1));
        noPopup.put("popup", false);
        create(noPopup);

        assertThat(titles(ownerPopups(), "$.data[*]")).containsExactly("모두", "사장님");
        assertThat(titles(body(send(get("/api/owner/notices"), owner, null)), "$.data.items[*]"))
                .containsExactly("모달 꺼짐", "모두", "사장님");
    }

    @Test
    void popups_importantFirstThenRecent_atMostFive() throws Exception {
        for (int i = 1; i <= 6; i++) {
            create(notice("공지" + i, "OWNER", NOW.minusHours(10 - i), NOW.plusDays(1)));
        }
        Map<String, Object> important = notice("중요", "OWNER", NOW.minusDays(3), NOW.plusDays(1));
        important.put("important", true);
        create(important);

        assertThat(titles(ownerPopups(), "$.data[*]")).containsExactly("중요", "공지6", "공지5", "공지4", "공지3");
    }

    @Test
    void update_requiresCurrentVersion() throws Exception {
        String created = create(notice("처음", "OWNER", NOW, NOW.plusDays(1)));
        long noticeId = number(created, "$.data.noticeId");
        Map<String, Object> request = notice("고침", "ALL", NOW, NOW.plusDays(3));
        request.put("version", number(created, "$.data.version"));

        send(put("/api/admin/notices/" + noticeId), admin, json(request)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.noticeTitle").value(marker + " 고침"));
        send(put("/api/admin/notices/" + noticeId), admin, json(request)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("NOTICE_CHANGED"));
        request.remove("version");
        send(put("/api/admin/notices/" + noticeId), admin, json(request)).andExpect(status().isConflict());

        assertThat(audits()).hasSize(2).last().isEqualTo("NOTICE_UPDATE|" + marker + " 고침|모두 · 2026-12-22 ~ 2026-12-25");
    }

    @Test
    void delete_hidesEverywhereAndRecords() throws Exception {
        long noticeId = number(create(notice("지울 것", "OWNER", NOW, NOW.plusDays(1))), "$.data.noticeId");

        send(delete("/api/admin/notices/" + noticeId), admin, null).andExpect(status().isOk());

        send(get("/api/admin/notices/" + noticeId), admin, null).andExpect(status().isNotFound());
        send(delete("/api/admin/notices/" + noticeId), admin, null).andExpect(status().isNotFound());
        assertThat(adminTitles(null)).isEmpty();
        assertThat(titles(ownerPopups(), "$.data[*]")).isEmpty();
        assertThat(titles(body(send(get("/api/owner/notices"), owner, null)), "$.data.items[*]")).isEmpty();
        assertThat(jdbc.queryForObject("SELECT use_yn FROM tb_notice WHERE notice_id = ?", String.class, noticeId))
                .isEqualTo("N");
        assertThat(audits()).hasSize(2).last().asString().startsWith("NOTICE_DELETE|");
    }

    @Test
    void image_uploadKeepsVersion_andListsDoNotQueryPerNotice() throws Exception {
        String created = create(notice("사진 공지", "OWNER", NOW.minusHours(1), NOW.plusDays(1)));
        long noticeId = number(created, "$.data.noticeId");
        long version = number(created, "$.data.version");

        String uploaded = upload(noticeId);
        assertThat(JsonPath.<String>read(uploaded, "$.data.imageUrl")).startsWith("/api/files/");
        assertThat(number(uploaded, "$.data.version")).isEqualTo(version);
        assertThat(JsonPath.<String>read(ownerPopups(), "$.data[0].imageUrl")).startsWith("/api/files/");
        attach(noticeId);
        long popupQueries = countQueries("/api/owner/notices/popups");
        long listQueries = countQueries("/api/owner/notices");

        for (int i = 0; i < 2; i++) {
            long more = number(create(notice("사진 " + i, "OWNER", NOW, NOW.plusDays(1))), "$.data.noticeId");
            upload(more);
            attach(more);
        }
        assertThat(countQueries("/api/owner/notices/popups")).isEqualTo(popupQueries);
        assertThat(countQueries("/api/owner/notices")).isEqualTo(listQueries);

        send(delete("/api/admin/notices/" + noticeId + "/image"), admin, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.imageUrl").doesNotExist());
    }

    @Test
    void roles_areSeparated() throws Exception {
        send(get("/api/admin/notices"), owner, null).andExpect(status().isForbidden());
        send(post("/api/admin/notices"), owner, json(notice("x", "OWNER", NOW, NOW.plusDays(1))))
                .andExpect(status().isForbidden());
        Long customerId = jdbc.queryForObject(
                "INSERT INTO tb_user (user_name, user_role) VALUES ('손님', 'CUSTOMER') RETURNING user_id", Long.class);
        userIds.add(customerId);
        Cookie customer = cookie(customerId, UserRole.CUSTOMER);
        send(get("/api/owner/notices"), customer, null).andExpect(status().isForbidden());
        send(get("/api/owner/notices/popups"), customer, null).andExpect(status().isForbidden());
    }

    private Cookie cookie(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    private Map<String, Object> notice(String title, String audience, OffsetDateTime startsAt,
            OffsetDateTime endsAt) {
        return new HashMap<>(Map.of("noticeType", "NOTICE", "noticeAudience", audience,
                "noticeTitle", marker + " " + title, "bodyHtml", "<p>내용</p>", "startsAt", startsAt.toString(),
                "endsAt", endsAt.toString(), "popup", true, "important", false));
    }

    /** 테스트가 넣는 값에는 문자열·숫자·참거짓만 있다. */
    private static String json(Map<String, Object> values) {
        return values.entrySet().stream()
                .map(entry -> "\"" + entry.getKey() + "\":" + (entry.getValue() instanceof String text
                        ? "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
                        : entry.getValue()))
                .collect(java.util.stream.Collectors.joining(",", "{", "}"));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Cookie access, String body) throws Exception {
        request.with(csrf()).cookie(access).header("Idempotency-Key", UUID.randomUUID().toString());
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static long number(String body, String path) {
        return JsonPath.<Number>read(body, path).longValue();
    }

    private String create(Map<String, Object> request) throws Exception {
        return body(send(post("/api/admin/notices"), admin, json(request)).andExpect(status().isOk()));
    }

    private String upload(long noticeId) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", png());
        String uploaded = body(mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/notices/" + noticeId + "/image")
                .file(file).with(csrf()).cookie(admin)).andExpect(status().isOk()));
        imageGroupIds.add(jdbc.queryForObject("SELECT image_attach_file_group_id FROM tb_notice WHERE notice_id = ?",
                Long.class, noticeId));
        return uploaded;
    }

    private void attach(long noticeId) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", png());
        mockMvc.perform(multipart("/api/admin/notices/" + noticeId + "/files").file(file).with(csrf()).cookie(admin)
                .header("Idempotency-Key", UUID.randomUUID().toString())).andExpect(status().isOk());
        imageGroupIds.add(jdbc.queryForObject("SELECT attach_file_group_id FROM tb_notice WHERE notice_id = ?",
                Long.class, noticeId));
    }

    private static byte[] png() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    private String ownerPopups() throws Exception {
        return body(send(get("/api/owner/notices/popups"), owner, null).andExpect(status().isOk()));
    }

    /** 이 테스트가 만든 공지의 제목만, 응답 순서대로. */
    private List<String> titles(String body, String itemsPath) {
        return JsonPath.<List<String>>read(body, itemsPath + ".noticeTitle").stream()
                .filter(title -> title.startsWith(marker))
                .map(title -> title.substring(marker.length() + 1))
                .toList();
    }

    private List<String> adminTitles(String state) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/admin/notices");
        if (state != null) {
            request.param("status", state);
        }
        return titles(body(send(request, admin, null).andExpect(status().isOk())), "$.data.items[*]");
    }

    private long countQueries(String url) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        try {
            statistics.clear();
            send(get(url), owner, null).andExpect(status().isOk());
            return statistics.getPrepareStatementCount();
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    private List<String> audits() {
        return jdbc.query("SELECT audit_action, target_name, audit_detail FROM tb_admin_audit_log "
                        + "WHERE admin_user_id = ? ORDER BY admin_audit_log_id",
                (row, index) -> row.getString(1) + "|" + row.getString(2) + "|" + row.getString(3), adminId);
    }
}
