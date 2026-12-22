package com.delivery.user;

import com.delivery.support.AdminContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.user.entity.UserEntity;
import com.delivery.user.entity.UserRole;
import com.delivery.user.repository.UserRepository;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.UserCredentialVo;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;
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
class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private static String uniqueEmail() {
        return "owner-" + UUID.randomUUID() + "@test.com";
    }

    /** 작업 기록이 남는 메서드를 직접 부르므로 로그인한 운영자를 둔다. */
    @BeforeEach
    void loginAdmin() {
        String email = UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        AdminContext.login(userService.findCredentialByEmail(email).orElseThrow().userId());
    }

    @AfterEach
    void clearAdmin() {
        AdminContext.clear();
    }

    @Test
    void createOwnerWithPassword_storesEncryptedEmailHashAndBcrypt() {
        String email = uniqueEmail();

        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, "password123", "테스트 사장님");

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT user_email_enc, user_email_hash, user_password, user_role FROM tb_user WHERE user_id = ?",
                response.userId());
        assertThat((String) row.get("user_email_enc")).startsWith("v1:").doesNotContain("owner-");
        assertThat((String) row.get("user_email_hash")).hasSize(64);
        assertThat(passwordEncoder.matches("password123", (String) row.get("user_password"))).isTrue();
        assertThat(row.get("user_role")).isEqualTo("OWNER");
        assertThat(response.userName()).isEqualTo("테스트 사장님");
    }

    @Test
    void createOwnerWithPassword_sameEmailIgnoringCaseAndSpaces_rejected() {
        String email = uniqueEmail();
        userService.createOwnerWithPassword(email, "password123", "사장님1");

        assertThatThrownBy(() -> userService.createOwnerWithPassword(
                "  " + email.toUpperCase() + " ", "password123", "사장님2"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    }

    @Test
    void createOwnerWithPassword_thenReload_decryptsEmail() {
        String email = uniqueEmail();
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, "password123", "사장님");

        // 영속성 컨텍스트를 비워 DB에서 다시 읽게 한다 — EncryptConverter의 복호화 경로를 확인
        entityManager.flush();
        entityManager.clear();

        UserEntity reloaded = userRepository.findById(response.userId()).orElseThrow();
        assertThat(reloaded.getUserEmail()).isEqualTo(email.trim());
    }

    @Test
    void findCredentialByEmail_normalizesEmail() {
        String email = uniqueEmail();
        OwnerRegisterResponseVo response = userService.createOwnerWithPassword(email, "password123", "사장님");

        UserCredentialVo credential = userService.findCredentialByEmail(" " + email.toUpperCase()).orElseThrow();

        assertThat(credential.userId()).isEqualTo(response.userId());
        assertThat(credential.userRole()).isEqualTo(UserRole.OWNER);
        assertThat(passwordEncoder.matches("password123", credential.encodedPassword())).isTrue();
    }

    @Test
    void registerOwner_createsWithoutPassword_cannotLoginUntilSetup() {
        String email = uniqueEmail();

        OwnerRegisterResponseVo response = userService.registerOwner(new OwnerRegisterRequestVo(email, "사장님"));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT user_password, password_changed_at FROM tb_user WHERE user_id = ?", response.userId());
        assertThat(row.get("user_password")).isNull();
        assertThat(row.get("password_changed_at")).isNull();
        // 비밀번호가 없으면 로그인 검증 정보 자체가 조회되지 않는다(LOGIN_FAILED로 이어짐)
        assertThat(userService.findCredentialByEmail(email)).isEmpty();
    }

    @Test
    void registerOwner_duplicateEmail_rejected() {
        String email = uniqueEmail();
        userService.registerOwner(new OwnerRegisterRequestVo(email, "사장님1"));

        assertThatThrownBy(() -> userService.registerOwner(new OwnerRegisterRequestVo(email, "사장님2")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    }

    @Test
    void createAdminIfAbsent_createsOnce() {
        String email = "admin-" + UUID.randomUUID() + "@test.com";

        userService.createAdminIfAbsent(email, "adminpass123");
        Long userId = userService.findCredentialByEmail(email).orElseThrow().userId();
        userService.createAdminIfAbsent(email, "adminpass123");

        String userEmailHash = jdbcTemplate.queryForObject(
                "SELECT user_email_hash FROM tb_user WHERE user_id = ?", String.class, userId);
        Long count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM tb_user WHERE user_email_hash = ?", Long.class, userEmailHash);
        assertThat(count).isEqualTo(1L);
        assertThat(userService.findCredentialByEmail(email).orElseThrow().userRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void createAdminIfAbsent_emailBelongsToOwner_doesNotChangeRole() {
        String email = uniqueEmail();
        userService.createOwnerWithPassword(email, "password123", "사장님");

        userService.createAdminIfAbsent(email, "adminpass123");

        assertThat(userService.findCredentialByEmail(email).orElseThrow().userRole()).isEqualTo(UserRole.OWNER);
    }
}
