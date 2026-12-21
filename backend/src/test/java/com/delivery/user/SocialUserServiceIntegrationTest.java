package com.delivery.user;

import com.delivery.user.entity.SocialProvider;
import com.delivery.user.service.UserService;
import com.delivery.support.TestTags;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 간편 로그인 회원 가입·조회가 실제 DB에 반영되는지 확인한다.
 * {@code @Transactional}을 붙이지 않는다 — 가입이 커밋까지 되는지 확인해야 해서, 만든 데이터는 직접 지운다.
 */
@SpringBootTest
@Tag(TestTags.INTEGRATION)
class SocialUserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long userId;

    @AfterEach
    void cleanUp() {
        if (userId != null) {
            jdbcTemplate.update("DELETE FROM tb_social_account WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_idempotency_key WHERE user_id = ?", userId);
            jdbcTemplate.update("DELETE FROM tb_user WHERE user_id = ?", userId);
        }
    }

    @Test
    void registerSocialCustomer_savesUserAndSocialAccount_thenFindable() {
        String providerUserId = "kakao-" + UUID.randomUUID();

        userId = userService.registerSocialCustomer(SocialProvider.KAKAO, providerUserId, "카카오손님");

        Map<String, Object> userRow = jdbcTemplate.queryForMap(
                "SELECT user_role, user_email_enc, user_password, user_name FROM tb_user WHERE user_id = ?", userId);
        assertThat(userRow.get("user_role")).isEqualTo("CUSTOMER");
        assertThat(userRow.get("user_email_enc")).isNull();
        assertThat(userRow.get("user_password")).isNull();
        assertThat(userRow.get("user_name")).isEqualTo("카카오손님");

        Map<String, Object> socialRow = jdbcTemplate.queryForMap(
                "SELECT user_id, provider, provider_user_id FROM tb_social_account WHERE user_id = ?", userId);
        assertThat(socialRow.get("provider")).isEqualTo("KAKAO");
        assertThat(socialRow.get("provider_user_id")).isEqualTo(providerUserId);

        assertThat(userService.findUserIdBySocial(SocialProvider.KAKAO, providerUserId))
                .contains(userId);
    }

    @Test
    void findUserIdBySocial_unknownId_returnsEmpty() {
        assertThat(userService.findUserIdBySocial(SocialProvider.KAKAO, "unknown-" + UUID.randomUUID()))
                .isEmpty();
    }
}
