package com.delivery.auth;

import com.delivery.auth.entity.LoginType;
import com.delivery.auth.entity.UserLoginHistoryEntity;
import com.delivery.support.AdminQueryIntegrationSupport;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 운영자 로그인 이력 API를 실제 DB로 확인한다.
 */
@Tag(TestTags.INTEGRATION)
class LoginHistoryAdminIntegrationTest extends AdminQueryIntegrationSupport {

    private void record(Long userId, String emailHash, boolean success, OffsetDateTime at) {
        entityManager.persist(success
                ? UserLoginHistoryEntity.success(userId, emailHash, LoginType.EMAIL, "211.36.10.20", "agent", at)
                : UserLoginHistoryEntity.failure(userId, emailHash, LoginType.EMAIL,
                        UserLoginHistoryEntity.FAILURE_REASON_BAD_CREDENTIALS, "211.36.10.20", "agent", at));
    }

    @Test
    void list_filtersAndMasksPersonalData() throws Exception {
        String email = "zz-" + UUID.randomUUID() + "@test.com";
        Long userId = userService.createOwnerWithPassword(email, "OwnerPass1!", marker).userId();
        record(userId, userService.hashEmail(email), true, OffsetDateTime.now());
        record(userId, userService.hashEmail(email), false, OffsetDateTime.now().minusDays(40));

        String body = fetch(adminCookie(), "/api/admin/logins?q={q}", marker)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.counts.all").value(2))
                .andExpect(jsonPath("$.data.counts.fail").value(1))
                .andExpect(jsonPath("$.data.items[0].userName").value(marker))
                .andExpect(jsonPath("$.data.items[0].maskedEmail").value("z****@test.com"))
                .andExpect(jsonPath("$.data.items[0].maskedIp").value("211.36.**.**"))
                .andExpect(jsonPath("$.data.items[0].userRole").value("OWNER"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain(email, "211.36.10.20", userService.hashEmail(email), "agent");

        // 상태 필터는 건수에 걸리지 않고, 기간은 걸린다
        fetch(adminCookie(), "/api/admin/logins?q={q}&result=FAIL&from={from}&to={to}", marker,
                today.minusDays(6), today)
                .andExpect(jsonPath("$.data.counts.all").value(1))
                .andExpect(jsonPath("$.data.totalCount").value(0));
        fetch(adminCookie(), "/api/admin/logins?q={q}", email)
                .andExpect(jsonPath("$.data.counts.all").value(2));
    }

    @Test
    void list_unregisteredEmailHasNoPersonalColumns() throws Exception {
        String email = UUID.randomUUID() + "@test.com";
        record(null, userService.hashEmail(email), false, OffsetDateTime.now());

        fetch(adminCookie(), "/api/admin/logins?q={q}", email)
                .andExpect(jsonPath("$.data.counts.all").value(1))
                .andExpect(jsonPath("$.data.items[0].userName").isEmpty())
                .andExpect(jsonPath("$.data.items[0].maskedEmail").isEmpty())
                .andExpect(jsonPath("$.data.items[0].userRole").isEmpty());
    }

    @Test
    void list_ownerForbidden() throws Exception {
        fetch(cookie(createOwner(marker), UserRole.OWNER), "/api/admin/logins")
                .andExpect(status().isForbidden());
    }
}
