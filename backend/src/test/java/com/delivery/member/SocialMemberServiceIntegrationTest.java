package com.delivery.member;

import com.delivery.member.entity.SocialProvider;
import com.delivery.member.service.MemberService;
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
class SocialMemberServiceIntegrationTest {

    @Autowired
    private MemberService memberService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long memberId;

    @AfterEach
    void cleanUp() {
        if (memberId != null) {
            jdbcTemplate.update("DELETE FROM social_account WHERE member_id = ?", memberId);
            jdbcTemplate.update("DELETE FROM member WHERE id = ?", memberId);
        }
    }

    @Test
    void registerSocialCustomer_savesMemberAndSocialAccount_thenFindable() {
        String providerUserId = "kakao-" + UUID.randomUUID();

        memberId = memberService.registerSocialCustomer(SocialProvider.KAKAO, providerUserId, "카카오손님");

        Map<String, Object> memberRow = jdbcTemplate.queryForMap(
                "SELECT role, email_enc, password, nickname FROM member WHERE id = ?", memberId);
        assertThat(memberRow.get("role")).isEqualTo("CUSTOMER");
        assertThat(memberRow.get("email_enc")).isNull();
        assertThat(memberRow.get("password")).isNull();
        assertThat(memberRow.get("nickname")).isEqualTo("카카오손님");

        Map<String, Object> socialRow = jdbcTemplate.queryForMap(
                "SELECT member_id, provider, provider_user_id FROM social_account WHERE member_id = ?", memberId);
        assertThat(socialRow.get("provider")).isEqualTo("KAKAO");
        assertThat(socialRow.get("provider_user_id")).isEqualTo(providerUserId);

        assertThat(memberService.findMemberIdBySocial(SocialProvider.KAKAO, providerUserId))
                .contains(memberId);
    }

    @Test
    void findMemberIdBySocial_unknownId_returnsEmpty() {
        assertThat(memberService.findMemberIdBySocial(SocialProvider.KAKAO, "unknown-" + UUID.randomUUID()))
                .isEmpty();
    }
}
