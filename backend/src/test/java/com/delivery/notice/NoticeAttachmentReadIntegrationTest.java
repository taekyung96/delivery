package com.delivery.notice;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.global.idempotency.IdempotencyKeyRepository;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import static com.delivery.file.attachment.AttachmentFixtures.image;
import static com.delivery.file.attachment.AttachmentFixtures.pdf;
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
 * 공지 첨부파일과 읽음 표시 API. 로컬 DB에 다른 공지가 있을 수 있어 안 읽은 수는 처음 값과 비교한다.
 * 만든 행과 파일은 테스트가 끝나면 지운다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
// 업로드 경로를 바꾼 컨텍스트는 다른 테스트가 못 쓰므로 바로 닫아 DB 연결을 돌려준다
@DirtiesContext
class NoticeAttachmentReadIntegrationTest {

    private static final Path UPLOAD_DIR =
            Path.of(System.getProperty("java.io.tmpdir"), "delivery-test-attach-" + UUID.randomUUID());

    @DynamicPropertySource
    static void fileProperties(DynamicPropertyRegistry registry) {
        registry.add("file.local-path", UPLOAD_DIR::toString);
    }

    @AfterAll
    static void deleteUploads() throws IOException {
        FileSystemUtils.deleteRecursively(UPLOAD_DIR);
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
    private IdempotencyKeyRepository idempotencyKeyRepository;

    private final String marker = "it" + UUID.randomUUID().toString().substring(0, 8);
    private final List<Long> userIds = new ArrayList<>();
    private Long adminId;
    private Long ownerId;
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
        ownerId = newOwner();
        owner = cookie(ownerId, UserRole.OWNER);
    }

    @AfterEach
    void cleanUp() {
        List<Long> groupIds = jdbc.queryForList("SELECT g FROM (SELECT attach_file_group_id AS g FROM tb_notice "
                + "WHERE created_by_user_id = ? UNION SELECT image_attach_file_group_id FROM tb_notice "
                + "WHERE created_by_user_id = ?) t WHERE g IS NOT NULL", Long.class, adminId, adminId);
        for (Long userId : userIds) {
            jdbc.update("DELETE FROM tb_notice_read WHERE user_id = ?", userId);
        }
        jdbc.update("DELETE FROM tb_notice WHERE created_by_user_id = ?", adminId);
        for (Long groupId : groupIds) {
            jdbc.update("DELETE FROM tb_attach_file WHERE attach_file_group_id = ?", groupId);
            jdbc.update("DELETE FROM tb_attach_file_group WHERE attach_file_group_id = ?", groupId);
        }
        for (Long userId : userIds) {
            jdbc.update("DELETE FROM tb_admin_audit_log WHERE admin_user_id = ?", userId);
            jdbc.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbc.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    @Test
    void publicFileUrl_neverServesAttachments_butStillServesPhotos() throws Exception {
        long noticeId = notice("첨부", "OWNER", -1, 1);
        long pdfId = attach(noticeId, "a.pdf", pdf());
        long jpgId = attach(noticeId, "b.jpg", image("jpg"));
        String withImage = body(mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/notices/" + noticeId + "/image")
                .file(new MockMultipartFile("file", "p.png", "image/png", image("png"))).with(csrf()).cookie(admin))
                .andExpect(status().isOk()));

        for (long fileId : new long[] {pdfId, jpgId}) {
            mockMvc.perform(get("/api/files/" + fileId)).andExpect(status().isNotFound());
            mockMvc.perform(get("/api/files/" + fileId).cookie(admin)).andExpect(status().isNotFound());
        }
        mockMvc.perform(get(JsonPath.<String>read(withImage, "$.data.imageUrl"))).andExpect(status().isOk());
    }

    @Test
    void download_checksVisibilityGroupAndRole() throws Exception {
        long visible = notice("보임", "OWNER", -1, 1);
        long ended = notice("끝남", "ALL", -5, -1);
        long scheduled = notice("예정", "OWNER", 1, 2);
        long customer = notice("손님", "CUSTOMER", -1, 1);
        long deleted = notice("삭제", "OWNER", -1, 1);
        long visibleFile = attach(visible, "안내 자료.pdf", pdf());
        long endedFile = attach(ended, "a.pdf", pdf());
        long scheduledFile = attach(scheduled, "a.pdf", pdf());
        long customerFile = attach(customer, "a.pdf", pdf());
        long deletedFile = attach(deleted, "a.pdf", pdf());
        send(delete("/api/admin/notices/" + deleted), admin).andExpect(status().isOk());

        MockHttpServletResponse response = send(get(ownerFile(visible, visibleFile)), owner)
                .andExpect(status().isOk()).andReturn().getResponse();
        assertThat(response.getContentAsByteArray()).isEqualTo(pdf());
        assertThat(response.getContentType()).isEqualTo("application/pdf");
        assertThat(response.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        ContentDisposition disposition = ContentDisposition.parse(response.getHeader("Content-Disposition"));
        assertThat(disposition.isAttachment()).isTrue();
        assertThat(disposition.getFilename()).isEqualTo("안내 자료.pdf");

        send(get(ownerFile(ended, endedFile)), owner).andExpect(status().isOk());
        send(get(ownerFile(scheduled, scheduledFile)), owner).andExpect(status().isNotFound());
        send(get(ownerFile(customer, customerFile)), owner).andExpect(status().isNotFound());
        send(get(ownerFile(deleted, deletedFile)), owner).andExpect(status().isNotFound());
        // 다른 공지의 파일 ID를 섞으면 받을 수도 뺄 수도 없다
        send(get(ownerFile(visible, scheduledFile)), owner).andExpect(status().isNotFound());
        send(get(adminFile(visible, endedFile)), admin).andExpect(status().isNotFound());
        send(delete(adminFile(visible, endedFile)), admin).andExpect(status().isNotFound());
        send(get(adminFile(scheduled, scheduledFile)), admin).andExpect(status().isOk());

        mockMvc.perform(get(ownerFile(visible, visibleFile))).andExpect(status().isUnauthorized());
        mockMvc.perform(get(adminFile(visible, visibleFile))).andExpect(status().isUnauthorized());
        send(get(adminFile(visible, visibleFile)), owner).andExpect(status().isForbidden());
        send(delete(adminFile(visible, visibleFile)), owner).andExpect(status().isForbidden());

        send(delete(adminFile(visible, visibleFile)), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.files").isEmpty());
        send(get(ownerFile(visible, visibleFile)), owner).andExpect(status().isNotFound());
        send(get(adminFile(visible, visibleFile)), admin).andExpect(status().isNotFound());
    }

    @Test
    void attach_listsFiles_keepsVersion_andRecordsWithoutFileName() throws Exception {
        long noticeId = notice("목록", "OWNER", -1, 1);
        String before = body(send(get("/api/admin/notices/" + noticeId), admin));
        String key = UUID.randomUUID().toString();
        MockMultipartFile file = new MockMultipartFile("file", "비밀이름.pdf", "text/html", pdf());
        long first = number(body(upload(noticeId, file, key).andExpect(status().isOk())), "$.data");
        // 같은 키로 다시 와도 한 번만 올라간다
        assertThat(number(body(upload(noticeId, file, key).andExpect(status().isOk())), "$.data")).isEqualTo(first);
        long second = attach(noticeId, "b.pdf", pdf());

        for (String url : List.of("/api/owner/notices", "/api/owner/notices/popups")) {
            String items = url.endsWith("popups") ? "$.data[*]" : "$.data.items[*]";
            assertThat(JsonPath.<List<Number>>read(body(send(get(url), owner)),
                    items.replace("[*]", "[?(@.noticeId == " + noticeId + ")]") + ".files[*].attachFileId"))
                    .extracting(Number::longValue).containsExactly(first, second);
        }
        String detail = body(send(get("/api/admin/notices/" + noticeId), admin));
        assertThat(JsonPath.<List<String>>read(detail, "$.data.files[*].fileName"))
                .containsExactly("비밀이름.pdf", "b.pdf");
        assertThat(number(detail, "$.data.version")).isEqualTo(number(before, "$.data.version"));

        // 첨부 전에 연 편집 화면의 저장이 충돌하지 않는다
        send(put("/api/admin/notices/" + noticeId).contentType(MediaType.APPLICATION_JSON)
                .content(json("고침", "OWNER", -1, 1, number(before, "$.data.version"))), admin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.files.length()").value(2));

        send(delete(adminFile(noticeId, second)), admin).andExpect(status().isOk());
        assertThat(jdbc.queryForList("SELECT audit_action || '|' || target_name || '|' || audit_detail "
                + "FROM tb_admin_audit_log WHERE admin_user_id = ? AND audit_action LIKE 'NOTICE_FILE%' "
                + "ORDER BY admin_audit_log_id", String.class, adminId))
                .hasSize(3).noneMatch(row -> row.contains(".pdf"))
                .extracting(row -> row.substring(0, row.indexOf('|')))
                .containsExactly("NOTICE_FILE_ADD", "NOTICE_FILE_ADD", "NOTICE_FILE_REMOVE");
        assertThat(idempotencyKeyRepository.findAll()).filteredOn(stored -> stored.getUserId().equals(adminId))
                .isNotEmpty().noneMatch(stored -> stored.getResponseBody().contains(".pdf"));
    }

    @Test
    void sixthFile_isRejected_andRejectedFilesLeaveNothing() throws Exception {
        long noticeId = notice("다섯", "OWNER", -1, 1);
        upload(noticeId, new MockMultipartFile("file", "a.pdf", null, "MZ".getBytes()), UUID.randomUUID().toString())
                .andExpect(status().isBadRequest());
        assertThat(groupOf(noticeId)).isNull();
        for (int i = 0; i < 5; i++) {
            attach(noticeId, i + ".pdf", pdf());
        }
        long storedBefore = storedFiles();

        upload(noticeId, new MockMultipartFile("file", "6.pdf", null, pdf()), UUID.randomUUID().toString())
                .andExpect(status().isBadRequest());

        assertThat(activeFiles(noticeId)).isEqualTo(5);
        assertThat(storedFiles()).isEqualTo(storedBefore);
    }

    @Test
    void concurrentUploads_makeOneGroupWithFiveFiles() throws Exception {
        long noticeId = notice("동시", "OWNER", -1, 1);
        long privateGroups = privateGroups();
        long storedBefore = storedFiles();

        List<Integer> statuses = concurrently(8, () -> upload(noticeId,
                new MockMultipartFile("file", "a.pdf", null, pdf()), UUID.randomUUID().toString())
                .andReturn().getResponse().getStatus());

        assertThat(Collections.frequency(statuses, 200)).isEqualTo(5);
        assertThat(Collections.frequency(statuses, 400)).isEqualTo(3);
        assertThat(privateGroups()).isEqualTo(privateGroups + 1);
        assertThat(activeFiles(noticeId)).isEqualTo(5);
        assertThat(storedFiles()).isEqualTo(storedBefore + 5);
    }

    @Test
    void uploadLimits_stayFiveMegabytesForPhotosAndRecipientFiles() throws Exception {
        long noticeId = notice("한도", "OWNER", -1, 1);
        byte[] overFive = new byte[5 * 1024 * 1024 + 1];
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/notices/" + noticeId + "/image")
                        .file(new MockMultipartFile("file", "a.png", "image/png", overFive)).with(csrf()).cookie(admin))
                .andExpect(status().isContentTooLarge());
        mockMvc.perform(multipart("/api/admin/mail/campaigns/1/recipients")
                        .file(new MockMultipartFile("file", "a.xlsx", null, overFive)).with(csrf()).cookie(admin))
                .andExpect(status().isContentTooLarge());
        upload(noticeId, new MockMultipartFile("file", "a.pdf", null, new byte[10 * 1024 * 1024 + 1]),
                UUID.randomUUID().toString()).andExpect(status().isContentTooLarge());
    }

    @Test
    void read_countsOnlyVisibleOpenNotices_perUser() throws Exception {
        long base = unread(owner);
        Long otherId = newOwner();
        Cookie other = cookie(otherId, UserRole.OWNER);
        long first = notice("하나", "OWNER", -1, 1);
        long second = notice("둘", "ALL", -1, 1);
        long ended = notice("끝", "OWNER", -5, -1);
        long scheduled = notice("예정", "OWNER", 1, 2);
        long customer = notice("손님", "CUSTOMER", -1, 1);
        long deleted = notice("삭제", "OWNER", -1, 1);
        send(delete("/api/admin/notices/" + deleted), admin).andExpect(status().isOk());

        assertThat(unread(owner)).isEqualTo(base + 2);
        assertThat(isUnread(first)).isTrue();
        assertThat(isUnread(ended)).isFalse();

        for (long invisible : new long[] {scheduled, customer, deleted, Long.MAX_VALUE}) {
            send(put(readUrl(invisible)), owner).andExpect(status().isNotFound());
        }
        send(put(readUrl(first)), owner).andExpect(status().isOk());
        send(put(readUrl(first)), owner).andExpect(status().isOk());
        assertThat(concurrently(6, () -> send(put(readUrl(second)), owner).andReturn().getResponse().getStatus()))
                .containsOnly(200);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_notice_read WHERE user_id = ?", Long.class, ownerId))
                .isEqualTo(2);
        assertThat(unread(owner)).isEqualTo(base);
        assertThat(unread(other)).isEqualTo(base + 2);
        assertThat(isUnread(first)).isFalse();

        // 내용을 고쳐도 읽음은 그대로다
        String detail = body(send(get("/api/admin/notices/" + first), admin));
        send(put("/api/admin/notices/" + first).contentType(MediaType.APPLICATION_JSON)
                .content(json("고침", "OWNER", -1, 1, number(detail, "$.data.version"))), admin)
                .andExpect(status().isOk());
        assertThat(isUnread(first)).isFalse();

        send(put("/api/owner/notices/read-all"), other).andExpect(status().isOk());
        send(put("/api/owner/notices/read-all"), other).andExpect(status().isOk());
        assertThat(unread(other)).isZero();
    }

    private Long newOwner() {
        Long id = userService.createOwnerWithPassword(UUID.randomUUID() + "@test.com", "OwnerPass1!", marker).userId();
        userIds.add(id);
        jdbc.update("UPDATE tb_user SET password_change_required_yn = 'N' WHERE user_id = ?", id);
        return id;
    }

    private Cookie cookie(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    /** 게시 시작·끝은 지금부터의 날짜 차이다. */
    private long notice(String title, String audience, int startDays, int endDays) throws Exception {
        return number(body(send(post("/api/admin/notices").contentType(MediaType.APPLICATION_JSON)
                .content(json(title, audience, startDays, endDays, null)), admin).andExpect(status().isOk())),
                "$.data.noticeId");
    }

    private String json(String title, String audience, int startDays, int endDays, Long version) {
        OffsetDateTime now = OffsetDateTime.now();
        return "{\"noticeType\":\"NOTICE\",\"noticeAudience\":\"" + audience + "\",\"noticeTitle\":\"" + marker + " "
                + title + "\",\"bodyHtml\":\"<p>내용</p>\",\"startsAt\":\"" + now.plusDays(startDays)
                + "\",\"endsAt\":\"" + now.plusDays(endDays) + "\",\"popup\":true,\"important\":true,\"version\":"
                + version + "}";
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Cookie access) throws Exception {
        return mockMvc.perform(request.with(csrf()).cookie(access)
                .header("Idempotency-Key", UUID.randomUUID().toString()));
    }

    private ResultActions upload(long noticeId, MockMultipartFile file, String key) throws Exception {
        return mockMvc.perform(multipart("/api/admin/notices/" + noticeId + "/files").file(file).with(csrf())
                .cookie(admin).header("Idempotency-Key", key));
    }

    private long attach(long noticeId, String name, byte[] content) throws Exception {
        return number(body(upload(noticeId, new MockMultipartFile("file", name, null, content),
                UUID.randomUUID().toString()).andExpect(status().isOk())), "$.data");
    }

    private static String adminFile(long noticeId, long fileId) {
        return "/api/admin/notices/" + noticeId + "/files/" + fileId;
    }

    private static String ownerFile(long noticeId, long fileId) {
        return "/api/owner/notices/" + noticeId + "/files/" + fileId;
    }

    private static String readUrl(long noticeId) {
        return "/api/owner/notices/" + noticeId + "/read";
    }

    private long unread(Cookie access) throws Exception {
        return number(body(send(get("/api/owner/notices/unread-count"), access).andExpect(status().isOk())), "$.data");
    }

    private boolean isUnread(long noticeId) throws Exception {
        return JsonPath.<List<Boolean>>read(body(send(get("/api/owner/notices"), owner)),
                "$.data.items[?(@.noticeId == " + noticeId + ")].unread").getFirst();
    }

    private Long groupOf(long noticeId) {
        return jdbc.queryForObject("SELECT attach_file_group_id FROM tb_notice WHERE notice_id = ?", Long.class,
                noticeId);
    }

    private long activeFiles(long noticeId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM tb_attach_file WHERE attach_file_group_id = ? "
                + "AND use_yn = 'Y'", Long.class, groupOf(noticeId));
    }

    private long privateGroups() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM tb_attach_file_group WHERE public_yn = 'N'", Long.class);
    }

    private static long storedFiles() throws IOException {
        if (!Files.exists(UPLOAD_DIR)) {
            return 0;
        }
        try (Stream<Path> paths = Files.walk(UPLOAD_DIR)) {
            return paths.filter(Files::isRegularFile).count();
        }
    }

    private static List<Integer> concurrently(int count, Callable<Integer> task) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(count);
        try (ExecutorService executor = Executors.newFixedThreadPool(count)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                futures.add(executor.submit(() -> {
                    barrier.await();
                    return task.call();
                }));
            }
            List<Integer> results = new ArrayList<>();
            for (Future<Integer> future : futures) {
                results.add(future.get());
            }
            return results;
        }
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static long number(String body, String path) {
        return JsonPath.<Number>read(body, path).longValue();
    }
}
