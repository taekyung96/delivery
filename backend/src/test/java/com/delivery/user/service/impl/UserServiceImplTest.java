package com.delivery.user.service.impl;

import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.user.entity.UserEntity;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.mapper.UserAdminMapper;
import com.delivery.user.repository.UserPasswordHistoryRepository;
import com.delivery.user.repository.UserRepository;
import com.delivery.user.repository.SocialAccountRepository;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 동시 등록 경쟁으로 DB 유니크 제약을 위반했을 때 DUPLICATE_EMAIL로 바뀌는지,
 * BCrypt 한도(72바이트)를 넘는 비밀번호가 500 대신 INVALID_INPUT이 되는지,
 * 간편 로그인 이름 기본값·자르기가 올바른지 확인한다.
 */
class UserServiceImplTest {

    private static String randomBase64Key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private final UserRepository userRepository = mock(UserRepository.class);
    private final SocialAccountRepository socialAccountRepository = mock(SocialAccountRepository.class);
    private final UserPasswordHistoryRepository userPasswordHistoryRepository = mock(UserPasswordHistoryRepository.class);
    private final UserAdminMapper userAdminMapper = mock(UserAdminMapper.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final CryptoProperties cryptoProperties = new CryptoProperties(randomBase64Key(), randomBase64Key());
    private final Clock clock = Clock.systemUTC();
    private final UserServiceImpl userService = new UserServiceImpl(
            userRepository, socialAccountRepository, userPasswordHistoryRepository, userAdminMapper, passwordEncoder,
            cryptoProperties, mock(AdminAuditService.class),
            mock(AdminRoleService.class), clock);

    @Test
    void registerOwner_concurrentUniqueViolation_translatedToDuplicateEmail() {
        when(userRepository.existsByUserEmailHash(any())).thenReturn(false);
        when(userRepository.save(any(UserEntity.class)))
                .thenThrow(new DataIntegrityViolationException("tb_user_user_email_hash_uk"));

        assertThatThrownBy(() -> userService.registerOwner(
                new OwnerRegisterRequestVo("owner@test.com", "사장님")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    }

    @Test
    void createOwnerWithPassword_passwordOver72Bytes_rejectedAsInvalidInput() {
        // 한글 25자 = 75바이트. 글자 수 검사(8~64자)는 통과하지만 BCrypt 한도를 넘는다
        String koreanPassword = "가".repeat(25);

        assertThatThrownBy(() -> userService.createOwnerWithPassword("owner@test.com", koreanPassword, "사장님"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
        verify(passwordEncoder, never()).encode(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "  "})
    void registerSocialCustomer_blankUserName_defaultsToSonnim(String userName) {
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-1", userName);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getUserName()).isEqualTo("손님");
    }

    @Test
    void registerSocialCustomer_userNameOver50Chars_truncatedTo50() {
        String longUserName = "가".repeat(51);
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-2", longUserName);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getUserName()).hasSize(50).isEqualTo("가".repeat(50));
    }

    @Test
    void registerSocialCustomer_emojiUserName_truncatedByCodePoint() {
        // 이모지는 UTF-16 두 단위라, 49자 + 이모지 2개를 자를 때 이모지가 반으로 갈라지면 안 된다
        String emojiUserName = "가".repeat(49) + "😀😀";
        when(userRepository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.registerSocialCustomer(SocialProvider.KAKAO, "kakao-3", emojiUserName);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getUserName()).isEqualTo("가".repeat(49) + "😀");
    }
}
