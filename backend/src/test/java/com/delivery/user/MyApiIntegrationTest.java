package com.delivery.user;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.support.TestTags;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static com.delivery.support.ConcurrentRequests.async;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 손님 내 정보·배송지 API를 실제 DB와 보안 설정으로 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag(TestTags.INTEGRATION)
class MyApiIntegrationTest {

    private static final String ADDRESSES = "/api/my/addresses";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long customerId;
    private Long otherId;
    private Cookie customer;
    private Cookie other;

    @BeforeEach
    void setUp() {
        customerId = createCustomer();
        otherId = createCustomer();
        customer = cookie(customerId, UserRole.CUSTOMER);
        other = cookie(otherId, UserRole.CUSTOMER);
    }

    @AfterEach
    void cleanUp() {
        List.of(customerId, otherId).forEach(userId -> {
            for (String table : List.of("tb_user_address", "tb_idempotency_key", "tb_social_account", "tb_user")) {
                jdbcTemplate.update("DELETE FROM " + table + " WHERE user_id = ?", userId);
            }
        });
    }

    @Test
    void my_showsNameProviderAndAddressCount() throws Exception {
        add(customer, "집", false);

        mockMvc.perform(get("/api/my").cookie(customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userName").value("손님"))
                .andExpect(jsonPath("$.data.provider").value("KAKAO"))
                .andExpect(jsonPath("$.data.addressCount").value(1));
    }

    @Test
    void my_onlyForCustomers() throws Exception {
        mockMvc.perform(get("/api/my")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/my").cookie(cookie(customerId, UserRole.OWNER))).andExpect(status().isForbidden());
    }

    @Test
    void changeName_trimsAndSaves() throws Exception {
        changeName("  배고픈고양이😀 ").andExpect(status().isOk());

        assertThat(jdbcTemplate.queryForObject("SELECT user_name FROM tb_user WHERE user_id = ?", String.class,
                customerId)).isEqualTo("배고픈고양이😀");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", " 가 ", "스무글자를넘는닉네임은저장할수없어야합니다요"})
    void changeName_rejectsWrongLength(String name) throws Exception {
        changeName(name).andExpect(status().isBadRequest());
    }

    @Test
    void addresses_areEncrypted_andPhoneIsMaskedOnlyInList() throws Exception {
        long id = add(customer, "집", false);

        mockMvc.perform(get(ADDRESSES).cookie(customer))
                .andExpect(jsonPath("$.data[0].address").value("서울 강남구 테헤란로 123"))
                .andExpect(jsonPath("$.data[0].receiverPhone").value("010-****-5678"));
        mockMvc.perform(get(ADDRESSES + "/{id}", id).cookie(customer))
                .andExpect(jsonPath("$.data.receiverPhone").value("010-1234-5678"));
        assertThat(jdbcTemplate.queryForMap(
                "SELECT address_enc, address_detail_enc, receiver_phone_enc FROM tb_user_address "
                        + "WHERE user_address_id = ?", id).values())
                .allSatisfy(value -> assertThat((String) value).startsWith("v1:"));
    }

    @Test
    void default_firstIsAutomatic_canMove_andPassesToLatestWhenDeleted() throws Exception {
        long home = add(customer, "집", false);
        long office = add(customer, "회사", false);
        long parents = add(customer, "부모님 댁", false);
        assertDefault(home);

        mockMvc.perform(put(ADDRESSES + "/{id}/default", office).cookie(customer).with(csrf()))
                .andExpect(status().isOk());
        assertDefault(office);

        remove(customer, office).andExpect(status().isOk());
        assertDefault(parents);

        long added = add(customer, "학교", true);
        assertDefault(added);
    }

    @Test
    void update_changesValues_andKeepsDefaultWhenUnchecked() throws Exception {
        long id = add(customer, "집", false);

        send(put(ADDRESSES + "/{id}", id), customer, """
                {"addressName":"새집","address":"부산 해운대구 1","addressDetail":" ","receiverPhone":"01011112222",
                 "defaultAddress":false}""").andExpect(status().isOk());

        mockMvc.perform(get(ADDRESSES).cookie(customer))
                .andExpect(jsonPath("$.data[0].addressName").value("새집"))
                .andExpect(jsonPath("$.data[0].address").value("부산 해운대구 1"))
                .andExpect(jsonPath("$.data[0].addressDetail").isEmpty())
                .andExpect(jsonPath("$.data[0].receiverPhone").value("010-****-2222"));
        assertDefault(id);
    }

    @Test
    void otherCustomersAddress_isNotFound() throws Exception {
        long id = add(customer, "집", false);

        mockMvc.perform(get(ADDRESSES + "/{id}", id).cookie(other)).andExpect(status().isNotFound());
        send(put(ADDRESSES + "/{id}", id), other, body("남의 집", false)).andExpect(status().isNotFound());
        mockMvc.perform(put(ADDRESSES + "/{id}/default", id).cookie(other).with(csrf()))
                .andExpect(status().isNotFound());
        remove(other, id).andExpect(status().isNotFound());
        assertDefault(id);
    }

    @Test
    void add_rejectsInvalidInput() throws Exception {
        send(post(ADDRESSES), customer, """
                {"addressName":" ","address":"","receiverPhone":"123"}""").andExpect(status().isBadRequest());
    }

    /** 동시에 추가해도 10곳을 넘지 않고 기본은 하나다. */
    @Test
    void add_concurrently_keepsLimitAndSingleDefault() throws Exception {
        for (int i = 0; i < 7; i++) {
            add(customer, "배송지" + i, false);
        }

        List<CompletableFuture<MvcResult>> requests = IntStream.range(0, 6)
                .mapToObj(i -> async(() -> send(post(ADDRESSES), customer, body("동시" + i, true)).andReturn()))
                .toList();
        List<Integer> statuses = requests.stream().map(r -> r.join().getResponse().getStatus()).toList();

        assertThat(statuses).containsOnly(200, 409);
        assertThat(statuses).filteredOn(status -> status == 200).hasSize(3);
        assertThat(count("")).isEqualTo(10);
        assertThat(count(" AND default_yn = 'Y'")).isEqualTo(1);
    }

    private int count(String condition) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM tb_user_address WHERE user_id = ?" + condition,
                Integer.class, customerId);
    }

    private void assertDefault(long id) throws Exception {
        assertThat(jdbcTemplate.queryForList(
                "SELECT user_address_id FROM tb_user_address WHERE user_id = ? AND default_yn = 'Y'", Long.class,
                customerId)).containsExactly(id);
        mockMvc.perform(get(ADDRESSES).cookie(customer))
                .andExpect(jsonPath("$.data[0].userAddressId").value(id))
                .andExpect(jsonPath("$.data[0].defaultAddress").value(true));
    }

    private long add(Cookie cookie, String name, boolean defaultAddress) throws Exception {
        String json = send(post(ADDRESSES), cookie, body(name, defaultAddress)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.data.userAddressId")).longValue();
    }

    private String body(String name, boolean defaultAddress) {
        return """
                {"addressName":"%s","address":"서울 강남구 테헤란로 123","addressDetail":"401호",
                 "receiverPhone":"010-1234-5678","defaultAddress":%s}""".formatted(name, defaultAddress);
    }

    private ResultActions remove(Cookie cookie, long id) throws Exception {
        return mockMvc.perform(delete(ADDRESSES + "/{id}", id).cookie(cookie).with(csrf()));
    }

    private ResultActions changeName(String name) throws Exception {
        return send(put("/api/my/name"), customer, "{\"userName\":\"" + name + "\"}");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Cookie cookie, String body) throws Exception {
        return mockMvc.perform(request.cookie(cookie).with(csrf()).header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long createCustomer() {
        return userService.registerSocialCustomer(SocialProvider.KAKAO, "my-" + UUID.randomUUID(), "손님");
    }
    private Cookie cookie(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }
}
