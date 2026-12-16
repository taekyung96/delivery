package com.delivery.user.service.impl;

import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.EmailUtils;
import com.delivery.user.entity.UserEntity;
import com.delivery.user.entity.UserPasswordHistoryEntity;
import com.delivery.user.entity.UserRole;
import com.delivery.user.entity.SocialAccountEntity;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.repository.UserPasswordHistoryRepository;
import com.delivery.user.repository.UserRepository;
import com.delivery.user.repository.SocialAccountRepository;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.PasswordChangeReason;
import com.delivery.user.vo.UserAuthStatusVo;
import com.delivery.user.vo.UserCredentialVo;
import com.delivery.user.vo.UserSummaryVo;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 회원 등록·조회 구현.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String ADMIN_USER_NAME = "운영자";
    /** BCrypt가 처리하는 비밀번호 최대 길이(바이트). 한글은 1자가 3바이트라 글자 수 검사만으로는 막지 못한다. */
    private static final int BCRYPT_MAX_PASSWORD_BYTES = 72;
    private static final String DEFAULT_SOCIAL_USER_NAME = "손님";
    /** tb_user.user_name 컬럼 최대 길이. */
    private static final int USER_NAME_MAX_LENGTH = 50;

    private final UserRepository userRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final UserPasswordHistoryRepository userPasswordHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final CryptoProperties cryptoProperties;
    private final Clock clock;

    @Override
    @Transactional
    public OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request) {
        requireBcryptLength(request.password());
        String userEmailHash = hashEmail(request.email());
        if (userRepository.existsByUserEmailHash(userEmailHash)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        String encodedPassword = passwordEncoder.encode(request.password());
        UserEntity owner = UserEntity.createEmailUser(request.email().trim(), userEmailHash, encodedPassword,
                request.userName(), UserRole.OWNER);
        // 최초 비밀번호도 "설정"으로 보고 password_changed_at·credentials_changed_at을 기록한다
        owner.changePassword(encodedPassword, now);
        try {
            UserEntity saved = userRepository.save(owner);
            recordPasswordHistory(saved.getUserId(), encodedPassword, now);
            return new OwnerRegisterResponseVo(saved.getUserId(), saved.getUserName());
        } catch (DataIntegrityViolationException e) {
            // existsByUserEmailHash 확인과 저장 사이에 동시 등록이 끼어든 경우 — 유니크 제약 위반을 중복 이메일로 변환
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    @Override
    @Transactional
    public void createAdminIfAbsent(String email, String rawPassword) {
        requireBcryptLength(rawPassword);
        String userEmailHash = hashEmail(email);
        Optional<UserEntity> existing = userRepository.findByUserEmailHash(userEmailHash);
        if (existing.isPresent()) {
            if (existing.get().getUserRole() != UserRole.ADMIN) {
                log.warn("ADMIN_EMAIL이 운영자가 아닌 회원으로 이미 등록돼 있어요");
            }
            return;
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        String encodedPassword = passwordEncoder.encode(rawPassword);
        UserEntity admin = UserEntity.createEmailUser(email.trim(), userEmailHash, encodedPassword,
                ADMIN_USER_NAME, UserRole.ADMIN);
        admin.changePassword(encodedPassword, now);
        // 환경 변수로 만든 초기 비밀번호는 최초 로그인에서 변경을 강제한다 (S3)
        admin.requirePasswordChange();
        UserEntity saved = userRepository.save(admin);
        recordPasswordHistory(saved.getUserId(), encodedPassword, now);
        log.info("운영자 계정을 만들었어요");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserCredentialVo> findCredentialByEmail(String email) {
        return userRepository.findByUserEmailHash(hashEmail(email))
                .filter(user -> user.getUserPassword() != null)
                .map(this::toCredential);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserCredentialVo> findCredentialById(Long userId) {
        return userRepository.findById(userId)
                .filter(user -> user.getUserPassword() != null)
                .map(this::toCredential);
    }

    private UserCredentialVo toCredential(UserEntity user) {
        return new UserCredentialVo(user.getUserId(), user.getUserEmail(), user.getUserPassword(),
                user.getUserRole(), user.getUserStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummaryVo> findSummary(Long userId) {
        return userRepository.findById(userId).map(this::toSummary);
    }

    /** 손님(간편 로그인, 비밀번호 없음)은 변경 사유를 계산하지 않는다. */
    private UserSummaryVo toSummary(UserEntity user) {
        PasswordChangeReason reason = user.getUserRole() == UserRole.CUSTOMER
                ? null
                : PasswordChangeReason.of(user.isPasswordChangeRequired(), user.getPasswordChangedAt(),
                        OffsetDateTime.now(clock));
        return new UserSummaryVo(user.getUserId(), user.getUserName(), user.getUserRole(), reason);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAuthStatusVo> findAuthStatus(Long userId) {
        return userRepository.findByUserId(userId)
                .map(view -> new UserAuthStatusVo(view.getCredentialsChangedAt(), view.getUserStatus()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findUserIdBySocial(SocialProvider provider, String providerUserId) {
        return socialAccountRepository.findByProviderAndProviderUserId(provider, providerUserId)
                .map(SocialAccountEntity::getUserId);
    }

    @Override
    @Transactional
    public Long registerSocialCustomer(SocialProvider provider, String providerUserId, String userName) {
        UserEntity user = userRepository.save(UserEntity.createSocialUser(resolveUserName(userName)));
        socialAccountRepository.save(SocialAccountEntity.link(user.getUserId(), provider, providerUserId));
        return user.getUserId();
    }

    @Override
    public String hashEmail(String email) {
        return CryptoUtils.hmac(EmailUtils.normalize(email), cryptoProperties.hmacKeyBytes());
    }

    @Override
    @Transactional
    public void updateLastLoginAt(Long userId, OffsetDateTime at) {
        userRepository.findById(userId).ifPresent(user -> user.recordLogin(at));
    }

    @Override
    @Transactional
    public void changePassword(Long userId, String encodedPassword, OffsetDateTime at) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        // 바뀌기 전(지금 쓰던) 비밀번호를 이력에 남긴다 — "최근 3개"가 현재 비밀번호와 겹치지 않고
        // 정확히 그 전까지 쓰던 비밀번호들을 가리키게 하기 위해서다 (A3). 등록 시점 기록(recordPasswordHistory
        // 직접 호출부)은 반대로 "그때 막 설정한" 비밀번호를 남긴다 — 둘 다 "그 시점까지 쓴 비밀번호"라는
        // 점에서는 같다.
        recordPasswordHistory(userId, user.getUserPassword(), at);
        user.changePassword(encodedPassword, at);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> findRecentPasswordHashes(Long userId) {
        return userPasswordHistoryRepository.findTop3ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(UserPasswordHistoryEntity::getUserPassword)
                .toList();
    }

    @Override
    @Transactional
    public void suspend(Long adminUserId, Long targetUserId, OffsetDateTime at) {
        if (adminUserId.equals(targetUserId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        UserEntity target = requireOwner(targetUserId);
        target.suspend(at);
    }

    @Override
    @Transactional
    public void activate(Long targetUserId) {
        UserEntity target = requireOwner(targetUserId);
        target.activate();
    }

    /** 정지·정지 해제 대상은 사장님 계정만 허용한다 (A1). */
    private UserEntity requireOwner(Long targetUserId) {
        UserEntity target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (target.getUserRole() != UserRole.OWNER) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return target;
    }

    private void recordPasswordHistory(Long userId, String encodedPassword, OffsetDateTime at) {
        userPasswordHistoryRepository.save(UserPasswordHistoryEntity.create(userId, encodedPassword, at));
    }

    /** 이름이 비어 있으면 "손님", 50자를 넘으면 앞 50자로 자른다 (tb_user.user_name은 NOT NULL varchar(50)). */
    private String resolveUserName(String userName) {
        if (userName == null || userName.isBlank()) {
            return DEFAULT_SOCIAL_USER_NAME;
        }
        String trimmed = userName.trim();
        // varchar(50)는 문자(코드 포인트) 수 기준이라 UTF-16 길이로 자르면 이모지가 반으로 잘린다
        if (trimmed.codePointCount(0, trimmed.length()) > USER_NAME_MAX_LENGTH) {
            return trimmed.substring(0, trimmed.offsetByCodePoints(0, USER_NAME_MAX_LENGTH));
        }
        return trimmed;
    }

    private void requireBcryptLength(String rawPassword) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "비밀번호가 너무 길어요 (한글은 24자까지)");
        }
    }
}
