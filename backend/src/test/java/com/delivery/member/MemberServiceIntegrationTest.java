package com.delivery.member;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.member.entity.MemberEntity;
import com.delivery.member.entity.MemberRole;
import com.delivery.member.repository.MemberRepository;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.MemberCredentialVo;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;
import com.delivery.support.TestTags;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 사장님 등록·운영자 생성·로그인용 조회를 실제 DB로 확인한다. 데이터는 트랜잭션 롤백으로 지운다.
 */
@SpringBootTest
@Tag(TestTags.INTEGRATION)
@Transactional
class MemberServiceIntegrationTest {

    @Autowired
    private MemberService memberService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private EntityManager entityManager;

    private static String uniqueEmail() {
        return "owner-" + UUID.randomUUID() + "@test.com";
    }

    @Test
    void registerOwner_storesEncryptedEmailHashAndBcrypt() {
        String email = uniqueEmail();

        OwnerRegisterResponseVo response = memberService.registerOwner(
                new OwnerRegisterRequestVo(email, "password123", "테스트 사장님"));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT email_enc, email_hash, password, role FROM member WHERE id = ?", response.memberId());
        assertThat((String) row.get("email_enc")).startsWith("v1:").doesNotContain("owner-");
        assertThat((String) row.get("email_hash")).hasSize(64);
        assertThat(passwordEncoder.matches("password123", (String) row.get("password"))).isTrue();
        assertThat(row.get("role")).isEqualTo("OWNER");
        assertThat(response.nickname()).isEqualTo("테스트 사장님");
    }

    @Test
    void registerOwner_sameEmailIgnoringCaseAndSpaces_rejected() {
        String email = uniqueEmail();
        memberService.registerOwner(new OwnerRegisterRequestVo(email, "password123", "사장님1"));

        assertThatThrownBy(() -> memberService.registerOwner(
                new OwnerRegisterRequestVo("  " + email.toUpperCase() + " ", "password123", "사장님2")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    }

    @Test
    void registerOwner_thenReload_decryptsEmail() {
        String email = uniqueEmail();
        OwnerRegisterResponseVo response = memberService.registerOwner(
                new OwnerRegisterRequestVo(email, "password123", "사장님"));

        // 영속성 컨텍스트를 비워 DB에서 다시 읽게 한다 — EncryptConverter의 복호화 경로를 확인
        entityManager.flush();
        entityManager.clear();

        MemberEntity reloaded = memberRepository.findById(response.memberId()).orElseThrow();
        assertThat(reloaded.getEmail()).isEqualTo(email.trim());
    }

    @Test
    void findCredentialByEmail_normalizesEmail() {
        String email = uniqueEmail();
        OwnerRegisterResponseVo response = memberService.registerOwner(
                new OwnerRegisterRequestVo(email, "password123", "사장님"));

        MemberCredentialVo credential = memberService.findCredentialByEmail(" " + email.toUpperCase()).orElseThrow();

        assertThat(credential.memberId()).isEqualTo(response.memberId());
        assertThat(credential.role()).isEqualTo(MemberRole.OWNER);
        assertThat(passwordEncoder.matches("password123", credential.encodedPassword())).isTrue();
    }

    @Test
    void createAdminIfAbsent_createsOnce() {
        String email = "admin-" + UUID.randomUUID() + "@test.com";

        memberService.createAdminIfAbsent(email, "adminpass123");
        Long memberId = memberService.findCredentialByEmail(email).orElseThrow().memberId();
        memberService.createAdminIfAbsent(email, "adminpass123");

        String emailHash = jdbcTemplate.queryForObject(
                "SELECT email_hash FROM member WHERE id = ?", String.class, memberId);
        Long count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM member WHERE email_hash = ?", Long.class, emailHash);
        assertThat(count).isEqualTo(1L);
        assertThat(memberService.findCredentialByEmail(email).orElseThrow().role()).isEqualTo(MemberRole.ADMIN);
    }

    @Test
    void createAdminIfAbsent_emailBelongsToOwner_doesNotChangeRole() {
        String email = uniqueEmail();
        memberService.registerOwner(new OwnerRegisterRequestVo(email, "password123", "사장님"));

        memberService.createAdminIfAbsent(email, "adminpass123");

        assertThat(memberService.findCredentialByEmail(email).orElseThrow().role()).isEqualTo(MemberRole.OWNER);
    }
}
