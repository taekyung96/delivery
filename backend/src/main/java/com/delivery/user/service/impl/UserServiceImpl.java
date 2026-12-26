package com.delivery.user.service.impl;

import com.delivery.audit.service.AdminAuditService;
import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.audit.entity.AuditAction;
import com.delivery.user.vo.AdminAccountVo;
import java.util.Set;
import java.util.Collection;
import com.delivery.global.response.PageResponseVo;
import com.delivery.user.vo.OwnerMailTargetVo;
import com.delivery.user.entity.OwnerFilter;
import com.delivery.global.crypto.CryptoProperties;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.CryptoUtils;
import com.delivery.global.util.EmailUtils;
import com.delivery.global.util.MaskingUtils;
import com.delivery.global.util.PasswordPolicy;
import com.delivery.global.util.SqlUtils;
import com.delivery.user.entity.UserEntity;
import com.delivery.user.entity.UserPasswordHistoryEntity;
import com.delivery.user.entity.UserRole;
import com.delivery.user.entity.SocialAccountEntity;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.mapper.UserAdminMapper;
import com.delivery.user.repository.UserPasswordHistoryRepository;
import com.delivery.user.repository.UserRepository;
import com.delivery.user.repository.SocialAccountRepository;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerContactVo;
import com.delivery.user.vo.OwnerDetailVo;
import com.delivery.user.vo.OwnerListItemResponseVo;
import com.delivery.user.vo.OwnerListResponseVo;
import com.delivery.user.vo.OwnerListRowVo;
import com.delivery.user.vo.OwnerStatus;
import com.delivery.user.vo.OwnerStatusCountsVo;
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
    /** 사장님 목록 한 페이지 크기 (D6). */
    private static final int OWNER_PAGE_SIZE = 20;

    private final UserRepository userRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final UserPasswordHistoryRepository userPasswordHistoryRepository;
    private final UserAdminMapper userAdminMapper;
    private final PasswordEncoder passwordEncoder;
    private final CryptoProperties cryptoProperties;
    private final AdminAuditService adminAuditService;
    private final AdminRoleService adminRoleService;
    private final Clock clock;

    @Override
    @Transactional
    public OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request) {
        String userEmailHash = hashEmail(request.email());
        if (userRepository.existsByUserEmailHash(userEmailHash)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        // 비밀번호 없이 만든다 — 사장님이 메일로 받은 설정 링크에서 직접 정한다 (D4). 설정 전에는
        // user_password가 NULL이라 findCredentialByEmail이 걸러내 로그인(LOGIN_FAILED)도 되지 않는다
        UserEntity owner = UserEntity.createEmailUser(request.email().trim(), userEmailHash, null,
                request.userName(), UserRole.OWNER);
        try {
            UserEntity saved = userRepository.save(owner);
            adminAuditService.record(AuditAction.OWNER_REGISTER, saved.getUserName() + " 사장님", "계정 안내 메일");
            return new OwnerRegisterResponseVo(saved.getUserId(), saved.getUserName());
        } catch (DataIntegrityViolationException e) {
            // existsByUserEmailHash 확인과 저장 사이에 동시 등록이 끼어든 경우 — 유니크 제약 위반을 중복 이메일로 변환
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    @Override
    @Transactional
    public OwnerRegisterResponseVo createOwnerWithPassword(String email, String rawPassword, String userName) {
        // shortcut: 정책 검사(S4·A4)를 건너뛴다 — 로컬 샘플 계정(owner-pass-1)·테스트 전용 헬퍼라서다.
        // 실제 등록(D4)은 비밀번호를 받지 않고 메일 설정 링크를 쓴다
        requireBcryptLength(rawPassword);
        String userEmailHash = hashEmail(email);
        if (userRepository.existsByUserEmailHash(userEmailHash)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        String encodedPassword = passwordEncoder.encode(rawPassword);
        UserEntity owner = UserEntity.createEmailUser(email.trim(), userEmailHash, encodedPassword, userName,
                UserRole.OWNER);
        // 최초 비밀번호도 "설정"으로 보고 password_changed_at·credentials_changed_at을 기록한다
        owner.changePassword(encodedPassword, now);
        try {
            UserEntity saved = userRepository.save(owner);
            recordPasswordHistory(saved.getUserId(), encodedPassword, now);
            return new OwnerRegisterResponseVo(saved.getUserId(), saved.getUserName());
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public OwnerContactVo requireActiveOwnerContact(Long userId) {
        UserEntity owner = requireRole(userId, UserRole.OWNER);
        if (!owner.isActive()) {
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }
        return new OwnerContactVo(owner.getUserId(), owner.getUserEmail(), owner.getUserName());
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
        UserEntity admin = UserEntity.createAdmin(email.trim(), userEmailHash, encodedPassword,
                ADMIN_USER_NAME, adminRoleService.masterRoleId());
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
        OffsetDateTime expiresAt = user.getUserRole() == UserRole.CUSTOMER
                ? null
                : PasswordChangeReason.expiresAt(user.getPasswordChangedAt());
        return new UserSummaryVo(user.getUserId(), user.getUserName(), user.getUserRole(), reason, expiresAt);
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
    @Transactional(readOnly = true)
    public Optional<String> findEmail(Long userId) {
        return userRepository.findById(userId).map(UserEntity::getUserEmail);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OwnerMailTargetVo> findMailTargets(OwnerFilter filter) {
        return userAdminMapper.findMailTargets(filter.name()).stream()
                .map(row -> new OwnerMailTargetVo(row.userId(), row.userName(),
                        CryptoUtils.decrypt(row.userEmailEnc(), cryptoProperties.encryptSecretKey()), row.storeName()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> findSuspendedEmailHashes(Collection<String> emailHashes) {
        return emailHashes.isEmpty() ? Set.of() : Set.copyOf(userAdminMapper.findSuspendedEmailHashes(emailHashes));
    }

    @Override
    @Transactional
    public void updateLastLoginAt(Long userId, OffsetDateTime at) {
        userRepository.findById(userId).ifPresent(user -> user.recordLogin(at));
    }

    @Override
    @Transactional
    public void changePasswordChecked(Long userId, String rawNewPassword, OffsetDateTime at) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        PasswordPolicy.validate(rawNewPassword, user.getUserEmail());
        String currentPassword = user.getUserPassword();
        boolean reused = (currentPassword != null && passwordEncoder.matches(rawNewPassword, currentPassword))
                || findRecentPasswordHashes(userId).stream()
                        .anyMatch(hash -> passwordEncoder.matches(rawNewPassword, hash));
        if (reused) {
            throw new BusinessException(ErrorCode.PASSWORD_REUSED);
        }
        String encodedPassword = passwordEncoder.encode(rawNewPassword);
        // 바뀌기 전(지금 쓰던) 비밀번호를 이력에 남긴다 — "최근 3개"가 현재 비밀번호와 겹치지 않고
        // 정확히 그 전까지 쓰던 비밀번호들을 가리키게 하기 위해서다 (A3). 이전 비밀번호가 없으면(최초 설정,
        // Task3) 지금 막 정한 값을 대신 남긴다 — registerOwner류가 "그때 막 설정한" 비밀번호를 남기는 것과 같다.
        recordPasswordHistory(userId, currentPassword != null ? currentPassword : encodedPassword, at);
        user.changePassword(encodedPassword, at);
    }

    /** 최근 비밀번호 해시 3개(최신순) — 재사용 금지(A3) 검사용. changePasswordChecked 안에서만 쓴다. */
    private List<String> findRecentPasswordHashes(Long userId) {
        return userPasswordHistoryRepository.findTop3ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(UserPasswordHistoryEntity::getUserPassword)
                .toList();
    }

    @Override
    @Transactional
    public void invalidateCredentials(Long userId, OffsetDateTime at) {
        userRepository.findById(userId).ifPresent(user -> user.invalidateCredentials(at));
    }

    @Override
    @Transactional
    public void suspend(Long adminUserId, Long targetUserId, OffsetDateTime at, UserRole role) {
        if (adminUserId.equals(targetUserId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        UserEntity target = requireRole(targetUserId, role);
        target.suspend(at);
        recordAccountAction(AuditAction.ACCOUNT_SUSPEND, target);
    }

    @Override
    @Transactional
    public void activate(Long targetUserId, UserRole role) {
        UserEntity target = requireRole(targetUserId, role);
        target.activate();
        recordAccountAction(AuditAction.ACCOUNT_ACTIVATE, target);
    }

    private void recordAccountAction(AuditAction action, UserEntity target) {
        if (target.getUserRole() == UserRole.ADMIN) {
            adminAuditService.record(action, target.getUserName() + " 운영자", null, target.getUserId());
        } else {
            adminAuditService.record(action, target.getUserName() + " 사장님", null);
        }
    }

    @Override
    @Transactional
    public Long createInvitedAdmin(String email, String userName, Long adminRoleId) {
        String userEmailHash = hashEmail(email);
        if (userRepository.existsByUserEmailHash(userEmailHash)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        try {
            return userRepository.save(UserEntity.createAdmin(email.trim(), userEmailHash, null, userName,
                    adminRoleId)).getUserId();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AdminAccountVo> findAdmin(Long userId) {
        return userRepository.findById(userId)
                .filter(user -> user.getUserRole() == UserRole.ADMIN)
                .map(user -> new AdminAccountVo(user.getUserId(), user.getUserName(), user.getUserEmail(),
                        user.getAdminRoleId(), user.isActive()));
    }

    @Override
    @Transactional
    public void changeAdminRole(Long userId, Long adminRoleId) {
        requireRole(userId, UserRole.ADMIN).changeAdminRole(adminRoleId);
    }

    @Override
    @Transactional(readOnly = true)
    public OwnerListResponseVo listOwners(String status, String q, int page) {
        OwnerStatus parsedStatus = parseOwnerStatus(status);
        String emailHash = null;
        String nameLike = null;
        String trimmedQ = q == null ? "" : q.trim();
        if (!trimmedQ.isEmpty()) {
            if (trimmedQ.contains("@")) {
                emailHash = hashEmail(trimmedQ);
            } else {
                nameLike = SqlUtils.containsPattern(trimmedQ);
            }
        }
        OwnerStatusCountsVo counts = userAdminMapper.countByStatus(emailHash, nameLike);
        long totalCount = totalCountFor(parsedStatus, counts);
        int safePage = Math.max(page, 0);
        List<OwnerListRowVo> rows = userAdminMapper.findOwners(
                parsedStatus == null ? null : parsedStatus.name(), emailHash, nameLike,
                (long) safePage * OWNER_PAGE_SIZE, OWNER_PAGE_SIZE);
        List<OwnerListItemResponseVo> items = rows.stream().map(this::toListItem).toList();
        int totalPages = PageResponseVo.totalPages(totalCount, OWNER_PAGE_SIZE);
        return new OwnerListResponseVo(items, safePage, totalPages, totalCount, counts);
    }

    private OwnerStatus parseOwnerStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return OwnerStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "상태 값이 올바르지 않아요");
        }
    }

    private long totalCountFor(OwnerStatus status, OwnerStatusCountsVo counts) {
        if (status == null) {
            return counts.all();
        }
        return switch (status) {
            case ACTIVE -> counts.active();
            case PENDING -> counts.pending();
            case SUSPENDED -> counts.suspended();
        };
    }

    private OwnerListItemResponseVo toListItem(OwnerListRowVo row) {
        String email = CryptoUtils.decrypt(row.userEmailEnc(), cryptoProperties.encryptSecretKey());
        OwnerStatus ownerStatus = OwnerStatus.of(row.userStatus(), row.hasPassword());
        return new OwnerListItemResponseVo(row.userId(), row.userName(), MaskingUtils.maskEmail(email),
                row.storeName(), ownerStatus, row.lastLoginAt(), row.createdAt());
    }

    @Override
    @Transactional(readOnly = true)
    public OwnerDetailVo findOwnerDetail(Long userId) {
        UserEntity user = userRepository.findById(userId)
                .filter(u -> u.getUserRole() == UserRole.OWNER)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        OwnerStatus ownerStatus = OwnerStatus.of(user.getUserStatus(), user.getUserPassword() != null);
        return new OwnerDetailVo(user.getUserId(), user.getUserName(), user.getUserEmail(), ownerStatus,
                user.getCreatedAt(), user.getPasswordChangedAt(), user.getLastLoginAt());
    }

    private UserEntity requireRole(Long targetUserId, UserRole role) {
        UserEntity target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (target.getUserRole() != role) {
            // 운영자는 있다는 사실도 알리지 않는다 (L6)
            throw new BusinessException(target.getUserRole() == UserRole.ADMIN
                    ? ErrorCode.NOT_FOUND : ErrorCode.FORBIDDEN);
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
