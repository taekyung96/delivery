package com.delivery.store;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 사장님 가게 관리 API(§3)를 실제 DB·보안 설정으로 확인한다. 업로드 파일은 임시 폴더에 저장한다(local
 * 프로파일의 ./upload와 분리해 테스트 잔여 파일이 섞이지 않게 한다).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class StoreOwnerApiIntegrationTest {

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
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            // tb_store → tb_attach_file_group 순서로 FK가 걸려 있어, 그룹 ID를 먼저 받아 두고
            // store(참조하는 쪽)부터 지운 다음 그룹(참조되는 쪽)을 지운다
            List<Long> groupIds = jdbcTemplate.queryForList(
                    "SELECT image_attach_file_group_id FROM tb_store "
                            + "WHERE owner_user_id = ? AND image_attach_file_group_id IS NOT NULL",
                    Long.class, userId);
            for (Long groupId : groupIds) {
                jdbcTemplate.update("DELETE FROM tb_attach_file WHERE attach_file_group_id = ?", groupId);
            }
            jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id IN "
                    + "(SELECT store_id FROM tb_store WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM tb_store WHERE owner_user_id = ?", userId);
            for (Long groupId : groupIds) {
                jdbcTemplate.update("DELETE FROM tb_attach_file_group WHERE attach_file_group_id = ?", groupId);
            }
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private Long createOwner() {
        String email = "store-owner-" + UUID.randomUUID() + "@test.com";
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, "OwnerPass1!", "사장님");
        createdUserIds.add(response.userId());
        return response.userId();
    }

    private Cookie loginOwner(Long userId) {
        return accessCookieFor(userId, UserRole.OWNER);
    }

    /**
     * 로그인 API를 거치지 않고 JWT를 직접 발급해 ACCESS_TOKEN 쿠키를 만든다 — 이 테스트는 API 권한 분기만
     * 확인하면 되므로, 사장님·손님 모두 이 방식으로 역할만 바꿔 만든다.
     */
    private Cookie accessCookieFor(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    private byte[] jpegBytes(Color color, int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return out.toByteArray();
    }

    @Test
    void getMyStore_noStore_returnsNullData() throws Exception {
        Long ownerId = createOwner();
        Cookie access = loginOwner(ownerId);

        mockMvc.perform(get("/api/owner/store").cookie(access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void saveMyStore_firstPutCreates_secondPutUpdates() throws Exception {
        Long ownerId = createOwner();
        Cookie access = loginOwner(ownerId);
        String createBody = """
                {"storeName":"바삭치킨","categoryCodes":["CHICKEN"],"minOrderAmount":10000,"deliveryFee":3000}""";

        MvcResult created = mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storeName").value("바삭치킨"))
                .andExpect(jsonPath("$.data.open").value(false))
                .andReturn();
        Number storeId = (Number) JsonPath.read(created.getResponse().getContentAsString(),
                "$.data.storeId");

        String updateBody = """
                {"storeName":"바삭치킨 역삼점","categoryCodes":["KOREAN"],"minOrderAmount":15000,"deliveryFee":2000}""";
        mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.storeId").value(storeId.intValue()))
                .andExpect(jsonPath("$.data.storeName").value("바삭치킨 역삼점"))
                .andExpect(jsonPath("$.data.categoryCodes[0]").value("KOREAN"))
                .andExpect(jsonPath("$.data.minOrderAmount").value(15000))
                .andExpect(jsonPath("$.data.deliveryFee").value(2000));

        // 가게는 1명당 1개 — 다시 조회해도 같은 storeId 1건이어야 한다
        Long count = jdbcTemplate.queryForObject("SELECT count(*) FROM tb_store WHERE owner_user_id = ?",
                Long.class, ownerId);
        assertThat(count).isEqualTo(1L);
    }

    /** 분류는 여러 개를 고를 수 있고, 다시 저장하면 뺀 것은 지워지고 남긴 것·더한 것만 남는다 (ADR 0024). */
    @Test
    void saveMyStore_multipleCategories_replaced() throws Exception {
        Cookie access = loginOwner(createOwner());
        saveCategories(access, "[\"SNACK\",\"CHICKEN\"]").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryCodes", contains("CHICKEN", "SNACK")));
        saveCategories(access, "[\"CHICKEN\",\"PIZZA\",\"CAFE\"]").andExpect(status().isOk());

        mockMvc.perform(get("/api/owner/store").cookie(access))
                .andExpect(jsonPath("$.data.categoryCodes", contains("CAFE", "CHICKEN", "PIZZA")));
    }

    @Test
    void saveMyStore_categoryCountOutOfRange_rejected() throws Exception {
        Cookie access = loginOwner(createOwner());
        for (String codes : List.of("[]", "null", "[\"CHICKEN\",\"PIZZA\",\"CAFE\",\"SNACK\"]", "[\"CHICKEN\",\"NONE\"]")) {
            saveCategories(access, codes).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
        }
    }

    private ResultActions saveCategories(Cookie access, String codesJson) throws Exception {
        return mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(access)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"storeName\":\"가게\",\"categoryCodes\":" + codesJson
                        + ",\"minOrderAmount\":0,\"deliveryFee\":0}"));
    }

    @Test
    void saveMyStore_invalidCategory_rejected() throws Exception {
        Long ownerId = createOwner();
        Cookie access = loginOwner(ownerId);
        String body = """
                {"storeName":"가게","categoryCodes":["NOT_A_CATEGORY"],"minOrderAmount":0,"deliveryFee":0}""";

        mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
    }

    @Test
    void saveMyStore_amountOverRange_rejected() throws Exception {
        Long ownerId = createOwner();
        Cookie access = loginOwner(ownerId);
        String body = """
                {"storeName":"가게","categoryCodes":["CHICKEN"],"minOrderAmount":1000001,"deliveryFee":0}""";

        mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMyStore_doesNotLeakOtherOwnersStore() throws Exception {
        Long owner1 = createOwner();
        Long owner2 = createOwner();
        mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(loginOwner(owner1))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"storeName":"1번 가게","categoryCodes":["CHICKEN"],"minOrderAmount":0,"deliveryFee":0}"""));

        // 2번 사장님은 아직 가게가 없다 — 1번 가게가 보이면 안 된다
        mockMvc.perform(get("/api/owner/store").cookie(loginOwner(owner2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void changeOpen_noStore_returnsStoreNotFound() throws Exception {
        Cookie access = loginOwner(createOwner());

        mockMvc.perform(patch("/api/owner/store/open").with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"open\":true}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("STORE_NOT_FOUND"));
    }

    @Test
    void changeOpen_togglesImmediately_withoutSave() throws Exception {
        Cookie access = loginOwner(createOwner());
        mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(access)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"storeName":"가게","categoryCodes":["CHICKEN"],"minOrderAmount":0,"deliveryFee":0}"""));

        mockMvc.perform(patch("/api/owner/store/open").with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"open\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.open").value(true));

        mockMvc.perform(get("/api/owner/store").cookie(access))
                .andExpect(jsonPath("$.data.open").value(true));
    }

    @Test
    void changeImage_uploadsThenServes_oldImageBecomes404AfterReplace() throws Exception {
        Cookie access = loginOwner(createOwner());
        mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(access)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"storeName":"가게","categoryCodes":["CHICKEN"],"minOrderAmount":0,"deliveryFee":0}"""));

        MockMultipartFile firstImage = new MockMultipartFile("file", "store.jpg", "image/jpeg",
                jpegBytes(Color.RED, 100, 100));
        MvcResult first = mockMvc.perform(multipart(HttpMethod.PUT, "/api/owner/store/image")
                        .file(firstImage).with(csrf()).cookie(access))
                .andExpect(status().isOk())
                .andReturn();
        String firstImageUrl = JsonPath.read(first.getResponse().getContentAsString(),
                "$.data.imageUrl");
        assertThat(firstImageUrl).startsWith("/api/files/");

        mockMvc.perform(get(firstImageUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "public, max-age=31536000, immutable"));

        // 교체 — 이전 사진은 use_yn=N 처리되어 더는 조회되지 않아야 한다 (D7)
        MockMultipartFile secondImage = new MockMultipartFile("file", "store2.png", "image/png",
                toPngBytes(Color.BLUE, 200, 200));
        MvcResult second = mockMvc.perform(multipart(HttpMethod.PUT, "/api/owner/store/image")
                        .file(secondImage).with(csrf()).cookie(access))
                .andExpect(status().isOk())
                .andReturn();
        String secondImageUrl = JsonPath.read(second.getResponse().getContentAsString(),
                "$.data.imageUrl");
        assertThat(secondImageUrl).isNotEqualTo(firstImageUrl);

        mockMvc.perform(get(firstImageUrl)).andExpect(status().isNotFound());
        mockMvc.perform(get(secondImageUrl)).andExpect(status().isOk());
    }

    @Test
    void changeImage_fakeFileRenamedToJpg_rejected() throws Exception {
        Cookie access = loginOwner(createOwner());
        mockMvc.perform(put("/api/owner/store").with(csrf()).cookie(access)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"storeName":"가게","categoryCodes":["CHICKEN"],"minOrderAmount":0,"deliveryFee":0}"""));
        MockMultipartFile fake = new MockMultipartFile("file", "fake.jpg", "image/jpeg",
                "가짜 이미지".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/owner/store/image").file(fake).with(csrf()).cookie(access))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_FILE_TYPE"));
    }

    // 5MB 초과(413) 검증은 MockMvc의 multipart 빌더가 실제 서블릿 멀티파트 파싱(용량 검사 포함)을 타지
    // 않아 이 테스트 방식으로 재현할 수 없다 — GlobalExceptionHandlerTest에서 예외 매핑만 단위로 확인한다

    @Test
    void customer_cannotAccessOwnerStoreApi() throws Exception {
        Long customerId = userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-" + UUID.randomUUID(), "손님");
        createdUserIds.add(customerId);
        Cookie access = accessCookieFor(customerId, UserRole.CUSTOMER);

        mockMvc.perform(get("/api/owner/store").cookie(access))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymous_cannotAccessOwnerStoreApi() throws Exception {
        mockMvc.perform(get("/api/owner/store"))
                .andExpect(status().isUnauthorized());
    }

    private byte[] toPngBytes(Color color, int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
