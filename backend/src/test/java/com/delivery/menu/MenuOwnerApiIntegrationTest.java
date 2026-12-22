package com.delivery.menu;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.global.exception.BusinessException;
import com.delivery.menu.service.MenuCategoryService;
import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreSaveRequestVo;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.http.Cookie;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 사장님 메뉴 관리 API(계획서 §3)를 실제 DB·보안 설정으로 확인한다. 업로드 파일은 임시 폴더에 저장한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class MenuOwnerApiIntegrationTest {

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
    private StoreService storeService;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (Long userId : createdUserIds) {
            // tb_menu → tb_store → tb_attach_file_group 순서로 FK가 걸려 있어, 그룹 ID를 먼저 받아 두고
            // 참조하는 쪽(메뉴·가게)부터 지운 다음 그룹(참조되는 쪽)을 지운다
            List<Long> storeIds = jdbcTemplate.queryForList(
                    "SELECT store_id FROM tb_store WHERE owner_user_id = ?", Long.class, userId);
            List<Long> groupIds = new ArrayList<>(jdbcTemplate.queryForList(
                    "SELECT image_attach_file_group_id FROM tb_store "
                            + "WHERE owner_user_id = ? AND image_attach_file_group_id IS NOT NULL",
                    Long.class, userId));
            for (Long storeId : storeIds) {
                groupIds.addAll(jdbcTemplate.queryForList(
                        "SELECT image_attach_file_group_id FROM tb_menu "
                                + "WHERE store_id = ? AND image_attach_file_group_id IS NOT NULL",
                        Long.class, storeId));
                jdbcTemplate.update("DELETE FROM tb_menu WHERE store_id = ?", storeId);
                jdbcTemplate.update("DELETE FROM tb_menu_category WHERE store_id = ?", storeId);
            }
            for (Long groupId : groupIds) {
                jdbcTemplate.update("DELETE FROM tb_attach_file WHERE attach_file_group_id = ?", groupId);
            }
            jdbcTemplate.update("DELETE FROM tb_store_category WHERE store_id IN "
                    + "(SELECT store_id FROM tb_store WHERE owner_user_id = ?)", userId);
            jdbcTemplate.update("DELETE FROM tb_store WHERE owner_user_id = ?", userId);
            for (Long groupId : groupIds) {
                jdbcTemplate.update("DELETE FROM tb_attach_file_group WHERE attach_file_group_id = ?", groupId);
            }
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user_password_history WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    private Long createOwner() {
        String email = "menu-owner-" + UUID.randomUUID() + "@test.com";
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, "OwnerPass1!", "사장님");
        createdUserIds.add(response.userId());
        return response.userId();
    }

    /** 사장님 가게를 바로 만들어 둔다(서비스 직접 호출 — API 호출로 매번 만들면 테스트가 느려진다). */
    private void createStoreFor(Long ownerUserId) {
        storeService.saveMyStore(ownerUserId,
                new StoreSaveRequestVo("가게", Set.of("CHICKEN"), 0L, 0L));
    }

    private Cookie loginOwner(Long userId) {
        return accessCookieFor(userId, UserRole.OWNER);
    }

    private Cookie accessCookieFor(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    private Long createOwnerWithStore() {
        Long ownerId = createOwner();
        createStoreFor(ownerId);
        return ownerId;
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

    private byte[] pngBytes(Color color, int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private Long createMenu(Cookie access, String name) throws Exception {
        String body = """
                {"menuName":"%s","menuDescription":"설명","menuPrice":9000}""".formatted(name);
        MvcResult result = mockMvc.perform(post("/api/owner/menus").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        Number menuId = (Number) JsonPath.read(result.getResponse().getContentAsString(), "$.data.menuId");
        return menuId.longValue();
    }

    @Test
    void getMyMenus_noStore_returnsStoreNotFound() throws Exception {
        Cookie access = loginOwner(createOwner());

        mockMvc.perform(get("/api/owner/menus").cookie(access))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("STORE_NOT_FOUND"));
    }

    @Test
    void createMenu_noStore_returnsStoreNotFound() throws Exception {
        Cookie access = loginOwner(createOwner());

        mockMvc.perform(post("/api/owner/menus").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"menuName":"후라이드","menuDescription":null,"menuPrice":15000}"""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("STORE_NOT_FOUND"));
    }

    @Test
    void createMenu_thenAppearsInList_orderedByMenuId() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());

        Long firstId = createMenu(access, "후라이드");
        Long secondId = createMenu(access, "양념치킨");

        mockMvc.perform(get("/api/owner/menus").cookie(access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].menuId").value(firstId.intValue()))
                .andExpect(jsonPath("$.data[0].menuName").value("후라이드"))
                .andExpect(jsonPath("$.data[0].soldOut").value(false))
                .andExpect(jsonPath("$.data[1].menuId").value(secondId.intValue()));
    }

    @Test
    void updateMenu_changesInfo() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(access, "후라이드");

        mockMvc.perform(put("/api/owner/menus/" + menuId).with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"menuName":"후라이드 반마리","menuDescription":"바삭해요","menuPrice":12000}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.menuName").value("후라이드 반마리"))
                .andExpect(jsonPath("$.data.menuDescription").value("바삭해요"))
                .andExpect(jsonPath("$.data.menuPrice").value(12000));
    }

    @Test
    void changeSoldOut_immediatelyReflectedInList() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(access, "후라이드");

        mockMvc.perform(patch("/api/owner/menus/" + menuId + "/sold-out").with(csrf()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"soldOut\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soldOut").value(true));

        mockMvc.perform(get("/api/owner/menus").cookie(access))
                .andExpect(jsonPath("$.data[0].soldOut").value(true));
    }

    private ResultActions changeSignature(Cookie access, long menuId, boolean signature) throws Exception {
        return send(patch("/api/owner/menus/" + menuId + "/signature"), access, "{\"signature\":" + signature + "}");
    }

    /** 메뉴를 count개 만들고 모두 대표로 켠다. */
    private List<Long> createSignatureMenus(Cookie access, int count) throws Exception {
        List<Long> menuIds = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Long menuId = createMenu(access, "대표" + i);
            changeSignature(access, menuId, true).andExpect(status().isOk());
            menuIds.add(menuId);
        }
        return menuIds;
    }

    private long signatureCount(Cookie access) throws Exception {
        String json = mockMvc.perform(get("/api/owner/menus").cookie(access)).andReturn()
                .getResponse().getContentAsString();
        List<Boolean> flags = JsonPath.read(json, "$.data[*].signature");
        return flags.stream().filter(Boolean::booleanValue).count();
    }

    @Test
    void signature_turnOnAndOff_reflectedInList() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(access, "후라이드");
        assertThat(signatureCount(access)).isZero();

        changeSignature(access, menuId, true)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.signature").value(true));
        assertThat(signatureCount(access)).isEqualTo(1);

        changeSignature(access, menuId, false)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.signature").value(false));
        assertThat(signatureCount(access)).isZero();
    }

    @Test
    void signature_limitTen_deleteFreesSlot() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        List<Long> menuIds = createSignatureMenus(access, 10);
        Long extra = createMenu(access, "열한번째");

        changeSignature(access, extra, true)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("MENU_SIGNATURE_LIMIT"))
                .andExpect(jsonPath("$.error.message").value("대표 메뉴는 10개까지 고를 수 있어요"));
        // 이미 켜진 메뉴를 다시 켜는 요청은 성공한다
        changeSignature(access, menuIds.get(0), true).andExpect(status().isOk());
        // 품절 메뉴도 센다
        send(patch("/api/owner/menus/" + menuIds.get(1) + "/sold-out"), access, "{\"soldOut\":true}")
                .andExpect(status().isOk());
        changeSignature(access, extra, true).andExpect(status().isConflict());

        send(delete("/api/owner/menus/" + menuIds.get(0)), access, "").andExpect(status().isOk());
        changeSignature(access, extra, true).andExpect(status().isOk());
        assertThat(signatureCount(access)).isEqualTo(10);
    }

    @Test
    void signature_concurrentTurnOn_neverExceedsTen() throws Exception {
        Long ownerId = createOwnerWithStore();
        Cookie access = loginOwner(ownerId);
        createSignatureMenus(access, 9);
        Long first = createMenu(access, "경합1");
        Long second = createMenu(access, "경합2");

        for (int i = 0; i < 10; i++) {
            runTogether(() -> menuService.changeSignature(ownerId, first, true),
                    () -> menuService.changeSignature(ownerId, second, true));
            assertThat(signatureCount(access)).isEqualTo(10);
            menuService.changeSignature(ownerId, first, false);
            menuService.changeSignature(ownerId, second, false);
        }
    }

    @Test
    void signature_keptAfterEditSoldOutAndReorder() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        long menuId = createMenu(access, "후라이드");
        long category = createCategory(access, "치킨");
        changeSignature(access, menuId, true).andExpect(status().isOk());

        saveMenu(access, menuId, category);
        send(patch("/api/owner/menus/" + menuId + "/sold-out"), access, "{\"soldOut\":true}")
                .andExpect(status().isOk());
        send(put("/api/owner/menus/order"), access,
                "{\"groups\":[{\"menuCategoryId\":null,\"menuIds\":[" + menuId + "]}]}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].signature").value(true));
    }

    @Test
    void signature_otherOwnersMenuNotFound_customerForbidden() throws Exception {
        Cookie owner = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(owner, "후라이드");
        Long otherId = createOwnerWithStore();

        changeSignature(loginOwner(otherId), menuId, true)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("MENU_NOT_FOUND"));
        changeSignature(accessCookieFor(otherId, UserRole.CUSTOMER), menuId, true)
                .andExpect(status().isForbidden());
        assertThat(signatureCount(owner)).isZero();
    }

    @Test
    void deleteMenu_excludedFromList() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(access, "후라이드");

        mockMvc.perform(delete("/api/owner/menus/" + menuId).with(csrf()).cookie(access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").doesNotExist());

        mockMvc.perform(get("/api/owner/menus").cookie(access))
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void otherOwnersMenu_update_returnsMenuNotFound() throws Exception {
        Cookie owner1Access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(owner1Access, "후라이드");
        Cookie owner2Access = loginOwner(createOwnerWithStore());

        mockMvc.perform(put("/api/owner/menus/" + menuId).with(csrf()).cookie(owner2Access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"menuName":"가로채기","menuDescription":null,"menuPrice":1000}"""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("MENU_NOT_FOUND"));
    }

    @Test
    void otherOwnersMenu_delete_returnsMenuNotFound() throws Exception {
        Cookie owner1Access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(owner1Access, "후라이드");
        Cookie owner2Access = loginOwner(createOwnerWithStore());

        mockMvc.perform(delete("/api/owner/menus/" + menuId).with(csrf()).cookie(owner2Access))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("MENU_NOT_FOUND"));
    }

    @Test
    void otherOwnersMenu_image_returnsMenuNotFound() throws Exception {
        Cookie owner1Access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(owner1Access, "후라이드");
        Cookie owner2Access = loginOwner(createOwnerWithStore());
        MockMultipartFile image = new MockMultipartFile("file", "menu.jpg", "image/jpeg",
                jpegBytes(Color.RED, 100, 100));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/owner/menus/" + menuId + "/image")
                        .file(image).with(csrf()).cookie(owner2Access))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("MENU_NOT_FOUND"));
    }

    @Test
    void createMenu_blankName_rejected() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());

        mockMvc.perform(post("/api/owner/menus").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"menuName":"  ","menuDescription":null,"menuPrice":1000}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
    }

    @Test
    void createMenu_descriptionOverLength_rejected() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        String longDescription = "가".repeat(101);

        mockMvc.perform(post("/api/owner/menus").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"menuName":"후라이드","menuDescription":"%s","menuPrice":1000}"""
                                .formatted(longDescription)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
    }

    @Test
    void createMenu_priceOverRange_rejected() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());

        mockMvc.perform(post("/api/owner/menus").with(csrf()).header("Idempotency-Key", UUID.randomUUID().toString()).cookie(access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"menuName":"후라이드","menuDescription":null,"menuPrice":1000001}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changeImage_uploadsThenServes_oldImageBecomes404AfterReplace() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(access, "후라이드");

        MockMultipartFile firstImage = new MockMultipartFile("file", "menu.jpg", "image/jpeg",
                jpegBytes(Color.RED, 100, 100));
        MvcResult first = mockMvc.perform(multipart(HttpMethod.PUT, "/api/owner/menus/" + menuId + "/image")
                        .file(firstImage).with(csrf()).cookie(access))
                .andExpect(status().isOk())
                .andReturn();
        String firstImageUrl = JsonPath.read(first.getResponse().getContentAsString(), "$.data.imageUrl");
        assertThat(firstImageUrl).startsWith("/api/files/");
        mockMvc.perform(get(firstImageUrl)).andExpect(status().isOk());

        MockMultipartFile secondImage = new MockMultipartFile("file", "menu2.png", "image/png",
                pngBytes(Color.BLUE, 200, 200));
        MvcResult second = mockMvc.perform(multipart(HttpMethod.PUT, "/api/owner/menus/" + menuId + "/image")
                        .file(secondImage).with(csrf()).cookie(access))
                .andExpect(status().isOk())
                .andReturn();
        String secondImageUrl = JsonPath.read(second.getResponse().getContentAsString(), "$.data.imageUrl");
        assertThat(secondImageUrl).isNotEqualTo(firstImageUrl);

        mockMvc.perform(get(firstImageUrl)).andExpect(status().isNotFound());
        mockMvc.perform(get(secondImageUrl)).andExpect(status().isOk());
    }

    @Test
    void getMyMenus_mapsActiveImagePerMenu_withSameQueryCount() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        Long firstId = createMenu(access, "후라이드");
        uploadImage(access, firstId, Color.RED);
        String firstImageUrl = uploadImage(access, firstId, Color.BLUE);
        createMenu(access, "사진 없는 메뉴");
        long queriesWithOneImage = countQueriesOfMenuList(access);

        String secondImageUrl = uploadImage(access, createMenu(access, "양념치킨"), Color.GREEN);
        String thirdImageUrl = uploadImage(access, createMenu(access, "간장치킨"), Color.YELLOW);

        assertThat(countQueriesOfMenuList(access)).isEqualTo(queriesWithOneImage);
        mockMvc.perform(get("/api/owner/menus").cookie(access))
                .andExpect(jsonPath("$.data[0].imageUrl").value(firstImageUrl))
                .andExpect(jsonPath("$.data[1].imageUrl").isEmpty())
                .andExpect(jsonPath("$.data[2].imageUrl").value(secondImageUrl))
                .andExpect(jsonPath("$.data[3].imageUrl").value(thirdImageUrl));
    }

    /** 메뉴 사진을 올리고 응답의 사진 주소를 돌려준다. */
    private String uploadImage(Cookie access, Long menuId, Color color) throws Exception {
        MockMultipartFile image = new MockMultipartFile("file", "menu.jpg", "image/jpeg", jpegBytes(color, 100, 100));
        MvcResult result = mockMvc.perform(multipart(HttpMethod.PUT, "/api/owner/menus/" + menuId + "/image")
                        .file(image).with(csrf()).cookie(access))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.imageUrl");
    }

    /** 메뉴 목록을 한 번 조회할 때 JPA가 보내는 SQL 수를 센다. */
    private long countQueriesOfMenuList(Cookie access) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        try {
            statistics.clear();
            mockMvc.perform(get("/api/owner/menus").cookie(access)).andExpect(status().isOk());
            return statistics.getPrepareStatementCount();
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    @Test
    void changeImage_fakeFileRenamedToJpg_rejected() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        Long menuId = createMenu(access, "후라이드");
        MockMultipartFile fake = new MockMultipartFile("file", "fake.jpg", "image/jpeg",
                "가짜 이미지".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/owner/menus/" + menuId + "/image")
                        .file(fake).with(csrf()).cookie(access))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_FILE_TYPE"));
    }

    @Autowired
    private MenuCategoryService menuCategoryService;

    @Autowired
    private MenuService menuService;

    private ResultActions send(MockHttpServletRequestBuilder request, Cookie access, String body) throws Exception {
        return mockMvc.perform(request.with(csrf()).cookie(access)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createCategory(Cookie access, String name) throws Exception {
        MvcResult result = send(post("/api/owner/menu-categories"), access,
                "{\"menuCategoryName\":\"%s\"}".formatted(name)).andExpect(status().isOk()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.data.menuCategoryId"))
                .longValue();
    }

    private void saveMenu(Cookie access, long menuId, Long categoryId) throws Exception {
        send(put("/api/owner/menus/" + menuId), access,
                "{\"menuName\":\"메뉴\",\"menuPrice\":1000,\"menuCategoryId\":" + categoryId + "}")
                .andExpect(status().isOk());
    }

    /** "카테고리ID:메뉴ID" 형태로 목록 순서를 읽는다. */
    private List<String> menuLayout(Cookie access) throws Exception {
        String json = mockMvc.perform(get("/api/owner/menus").cookie(access)).andReturn()
                .getResponse().getContentAsString();
        List<Map<String, Object>> menus = JsonPath.read(json, "$.data");
        return menus.stream().map(menu -> menu.get("menuCategoryId") + ":" + menu.get("menuId")).toList();
    }

    @Test
    void categories_createRenameReorderList() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        long first = createCategory(access, "  치킨 ");
        long second = createCategory(access, "사이드");

        send(put("/api/owner/menu-categories/" + first), access, "{\"menuCategoryName\":\"대표\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.menuCategoryName").value("대표"));
        send(put("/api/owner/menu-categories/order"), access,
                "{\"menuCategoryIds\":[%d,%d]}".formatted(second, first))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].menuCategoryId").value((int) second));
        mockMvc.perform(get("/api/owner/menu-categories").cookie(access))
                .andExpect(jsonPath("$.data[0].menuCategoryName").value("사이드"))
                .andExpect(jsonPath("$.data[1].menuCategoryName").value("대표"));

        for (String ids : List.of("[%d]".formatted(first), "[%d,%d]".formatted(first, first),
                "[%d,%d,999999999]".formatted(first, second))) {
            send(put("/api/owner/menu-categories/order"), access, "{\"menuCategoryIds\":" + ids + "}")
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("MENU_LIST_CHANGED"));
        }
    }

    @Test
    void category_nameAndCountRules() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        long first = createCategory(access, "치킨");
        createCategory(access, "가".repeat(20));
        for (String name : List.of("   ", "가".repeat(21))) {
            send(post("/api/owner/menu-categories"), access, "{\"menuCategoryName\":\"%s\"}".formatted(name))
                    .andExpect(status().isBadRequest());
        }
        send(post("/api/owner/menu-categories"), access, "{\"menuCategoryName\":\" 치킨 \"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("MENU_CATEGORY_DUPLICATED"));
        send(put("/api/owner/menu-categories/" + first), access,
                "{\"menuCategoryName\":\"%s\"}".formatted("가".repeat(20)))
                .andExpect(status().isConflict());
        for (int i = 3; i <= 20; i++) {
            createCategory(access, "분류" + i);
        }
        send(post("/api/owner/menu-categories"), access, "{\"menuCategoryName\":\"스물하나\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void menus_appendMoveReorderAndCategoryDelete() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        long loose = createMenu(access, "콜라");
        long a = createMenu(access, "가");
        long b = createMenu(access, "나");
        long deleted = createMenu(access, "삭제될 메뉴");
        long category = createCategory(access, "치킨");
        saveMenu(access, a, category);
        saveMenu(access, b, category);
        saveMenu(access, deleted, category);
        send(delete("/api/owner/menus/" + deleted), access, "").andExpect(status().isOk());
        assertThat(menuLayout(access)).containsExactly(category + ":" + a, category + ":" + b, "null:" + loose);

        send(put("/api/owner/menus/order"), access, """
                {"groups":[{"menuCategoryId":%d,"menuIds":[%d,%d]},{"menuCategoryId":null,"menuIds":[%d]}]}"""
                .formatted(category, b, loose, a)).andExpect(status().isOk());
        List<String> saved = List.of(category + ":" + b, category + ":" + loose, "null:" + a);
        assertThat(menuLayout(access)).isEqualTo(saved);

        // 카테고리가 그대로인 저장은 순서를 바꾸지 않는다
        saveMenu(access, b, category);
        assertThat(menuLayout(access)).isEqualTo(saved);

        long other = createMenu(access, "다");
        send(delete("/api/owner/menu-categories/" + category), access, "").andExpect(status().isOk());
        assertThat(menuLayout(access)).containsExactly("null:" + a, "null:" + other, "null:" + b, "null:" + loose);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT menu_category_id FROM tb_menu WHERE menu_id = ?", Long.class, deleted)).isNull();
    }

    @Test
    void menuOrder_mismatchChangesNothing() throws Exception {
        Cookie access = loginOwner(createOwnerWithStore());
        long a = createMenu(access, "가");
        long b = createMenu(access, "나");
        Cookie other = loginOwner(createOwnerWithStore());
        long others = createMenu(other, "남의 메뉴");
        long othersCategory = createCategory(other, "남의 분류");
        List<String> before = menuLayout(access);

        String group = "{\"menuCategoryId\":%s,\"menuIds\":[%s]}";
        for (String groups : List.of(
                group.formatted("null", b + ""),
                group.formatted("null", b + "," + a + "," + a),
                group.formatted("null", b + "," + a + "," + others),
                group.formatted("null", b + "," + others),
                group.formatted("null", b + "") + "," + group.formatted("null", a + ""),
                group.formatted(othersCategory, b + "," + a))) {
            send(put("/api/owner/menus/order"), access, "{\"groups\":[" + groups + "]}")
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error.code").value("MENU_LIST_CHANGED"));
        }
        assertThat(menuLayout(access)).isEqualTo(before);
    }

    @Test
    void otherOwnersCategory_returnsNotFound() throws Exception {
        Cookie owner = loginOwner(createOwnerWithStore());
        long category = createCategory(owner, "치킨");
        Cookie other = loginOwner(createOwnerWithStore());
        long menuId = createMenu(other, "메뉴");

        for (ResultActions result : List.of(
                send(put("/api/owner/menu-categories/" + category), other, "{\"menuCategoryName\":\"x\"}"),
                send(delete("/api/owner/menu-categories/" + category), other, ""),
                send(put("/api/owner/menus/" + menuId), other,
                        "{\"menuName\":\"메뉴\",\"menuPrice\":1,\"menuCategoryId\":" + category + "}"),
                send(post("/api/owner/menus"), other,
                        "{\"menuName\":\"새\",\"menuPrice\":1,\"menuCategoryId\":" + category + "}"))) {
            result.andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("MENU_CATEGORY_NOT_FOUND"));
        }
    }

    /** 카테고리 삭제와 메뉴 저장, 같은 이름 추가가 겹쳐도 업무 예외 외의 오류가 나지 않는다. */
    @Test
    void category_concurrentRequests_neverFailUnexpectedly() throws Exception {
        Long ownerId = createOwnerWithStore();
        Long menuId = createMenu(loginOwner(ownerId), "메뉴");
        for (int i = 0; i < 10; i++) {
            Long category = menuCategoryService.createCategory(ownerId, "경합" + i).menuCategoryId();
            String name = "같은 이름" + i;
            runTogether(() -> menuCategoryService.deleteCategory(ownerId, category),
                    () -> menuService.updateMenu(ownerId, menuId,
                            new MenuSaveRequestVo("메뉴", null, 1000L, category, null)));
            runTogether(() -> menuCategoryService.createCategory(ownerId, name),
                    () -> menuCategoryService.createCategory(ownerId, name));
        }
    }

    private void runTogether(Runnable first, Runnable second) {
        CompletableFuture.allOf(Stream.of(first, second).map(task -> CompletableFuture.runAsync(() -> {
            try {
                task.run();
            } catch (BusinessException expected) {
                // 늦은 쪽의 404·409
            }
        })).toArray(CompletableFuture[]::new)).join();
    }

    @Test
    void customerAndAdmin_cannotAccessCategoryApi() throws Exception {
        Long userId = createOwner();
        for (UserRole role : List.of(UserRole.CUSTOMER, UserRole.ADMIN)) {
            mockMvc.perform(get("/api/owner/menu-categories").cookie(accessCookieFor(userId, role)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void customer_cannotAccessOwnerMenuApi() throws Exception {
        Long customerId = userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-" + UUID.randomUUID(),
                "손님");
        createdUserIds.add(customerId);
        Cookie access = accessCookieFor(customerId, UserRole.CUSTOMER);

        mockMvc.perform(get("/api/owner/menus").cookie(access))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_cannotAccessOwnerMenuApi() throws Exception {
        String email = "menu-admin-" + UUID.randomUUID() + "@test.com";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        Long adminId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM tb_user WHERE user_email_hash = ?", Long.class, userService.hashEmail(email));
        createdUserIds.add(adminId);
        Cookie access = accessCookieFor(adminId, UserRole.ADMIN);

        mockMvc.perform(get("/api/owner/menus").cookie(access))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymous_cannotAccessOwnerMenuApi() throws Exception {
        mockMvc.perform(get("/api/owner/menus"))
                .andExpect(status().isUnauthorized());
    }
}
