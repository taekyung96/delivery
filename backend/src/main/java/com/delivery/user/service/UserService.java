package com.delivery.user.service;

import com.delivery.user.entity.OwnerFilter;
import com.delivery.user.entity.SocialProvider;
import com.delivery.user.entity.UserRole;
import com.delivery.user.vo.AdminAccountVo;
import com.delivery.user.vo.OwnerMailTargetVo;
import com.delivery.user.vo.OwnerContactVo;
import com.delivery.user.vo.OwnerDetailVo;
import com.delivery.user.vo.OwnerListResponseVo;
import com.delivery.user.vo.UserAuthStatusVo;
import com.delivery.user.vo.UserCredentialVo;
import com.delivery.user.vo.UserSummaryVo;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.Optional;

/**
 * 회원 등록·조회.
 */
public interface UserService {

    /** 사장님 계정을 비밀번호 없이 등록한다. 같은 이메일(대소문자·공백 무시)이 있으면 DUPLICATE_EMAIL (D4). */
    OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request);

    /**
     * 비밀번호를 직접 지정해 사장님 계정을 만든다. 정책 검사·메일 발송 없이 바로 설정한다.
     * 로컬 샘플 데이터 초기화(ADR 0017)·테스트 전용 — 실제 등록 흐름(D4)은 메일로 보낸 설정 링크를 쓴다.
     * 같은 이메일이 있으면 DUPLICATE_EMAIL, 비밀번호가 72바이트를 넘으면 INVALID_INPUT.
     */
    OwnerRegisterResponseVo createOwnerWithPassword(String email, String rawPassword, String userName);

    /**
     * 비밀번호 설정 링크를 보낼 사장님 연락처를 조회한다. 대상이 사장님이 아니면 FORBIDDEN, 없으면 NOT_FOUND,
     * 정지된 계정이면 ACCOUNT_SUSPENDED를 던진다(재발송도 "정지된 계정" 문구로 안내 — 기존 코드 재사용).
     */
    OwnerContactVo requireActiveOwnerContact(Long userId);

    /** 같은 이메일 회원이 없을 때만 운영자 계정을 만든다. 비밀번호가 72바이트를 넘으면 INVALID_INPUT. 최초 로그인 때 변경을 강제한다 (S3). */
    void createAdminIfAbsent(String email, String rawPassword);

    /** 비밀번호가 있는(이메일 로그인) 회원의 로그인 검증 정보. */
    Optional<UserCredentialVo> findCredentialByEmail(String email);

    /** userId로 로그인 검증 정보를 조회한다 (비밀번호 변경 시 사용). */
    Optional<UserCredentialVo> findCredentialById(Long userId);

    /** 회원 요약 정보. 없으면 빈 값 — 예외는 호출하는 쪽이 자기 트랜잭션 안에서 던진다. */
    Optional<UserSummaryVo> findSummary(Long userId);

    /** 요청마다 조회하는 가벼운 인증 상태(계정 상태·토큰 무효화 기준 시각). 없으면 빈 값 (A1·A2). */
    Optional<UserAuthStatusVo> findAuthStatus(Long userId);

    /** 간편 로그인으로 연결된 회원 ID. 없으면 빈 값. */
    Optional<Long> findUserIdBySocial(SocialProvider provider, String providerUserId);

    /** 이메일 검색용 HMAC-SHA256 해시. auth 도메인이 로그인 잠금 계산(D1)에 쓴다 — 직접 중복 구현하지 않는다. */
    String hashEmail(String email);

    /** 회원의 이메일(평문). 없으면 빈 값. */
    Optional<String> findEmail(Long userId);

    /** 메일 캠페인 대상 사장님(정지 제외). */
    List<OwnerMailTargetVo> findMailTargets(OwnerFilter filter);

    /** 주어진 이메일 해시 가운데 정지 계정의 것. */
    Set<String> findSuspendedEmailHashes(Collection<String> emailHashes);

    /** 로그인 성공 시각을 기록한다. 회원이 없으면 아무것도 하지 않는다. */
    void updateLastLoginAt(Long userId, OffsetDateTime at);

    /**
     * 정책 검사(S4·A4)·최근 3개 재사용 금지(A3) 확인 후 비밀번호를 반영하고 이력 1건을 남긴다.
     * 비밀번호 변경(Task2)·설정(Task3, 이전 비밀번호 없음) 두 흐름이 함께 쓴다. "새 비밀번호가 현재와
     * 같은지"(PASSWORD_SAME_AS_CURRENT)는 BCrypt 비교가 필요해 호출하는 쪽(auth 도메인)이 먼저 끝내고 부른다.
     */
    void changePasswordChecked(Long userId, String rawNewPassword, OffsetDateTime at);

    /**
     * 비밀번호는 바꾸지 않고 Access 토큰 무효화 기준 시각만 갱신한다. 로그인 상태에서 비밀번호 변경 API로
     * 현재 비밀번호를 대입하는 시도가 임계치를 넘었을 때 쓴다 — 회원이 없으면 아무것도 하지 않는다.
     */
    void invalidateCredentials(Long userId, OffsetDateTime at);

    /** 계정을 정지한다. 대상의 역할이 role이 아니면 거절한다(운영자를 사장님 API로 열면 NOT_FOUND). */
    void suspend(Long adminUserId, Long targetUserId, OffsetDateTime at, UserRole role);

    /** 정지를 해제한다. */
    void activate(Long targetUserId, UserRole role);

    /** 비밀번호 없이 운영자를 만든다. 이미 있는 이메일이면 DUPLICATE_EMAIL. */
    Long createInvitedAdmin(String email, String userName, Long adminRoleId);

    /** 운영자가 아니거나 없으면 empty. */
    Optional<AdminAccountVo> findAdmin(Long userId);

    void changeAdminRole(Long userId, Long adminRoleId);

    /**
     * 사장님 목록 (검색·상태 필터·페이지, D1·D2·D5·D6).
     *
     * @param status ACTIVE·PENDING·SUSPENDED 중 하나, 전체면 null·빈 문자열. 그 외 값이면 INVALID_INPUT
     * @param q      '@'가 있으면 이메일 정확 검색, 아니면 이름 부분 검색. 없으면 전체
     * @param page   0부터 시작하는 페이지 번호
     */
    OwnerListResponseVo listOwners(String status, String q, int page);

    /** 사장님 상세(user 영역)만 조회한다. 대상이 사장님이 아니거나 없으면 NOT_FOUND. */
    OwnerDetailVo findOwnerDetail(Long userId);

    /**
     * 간편 로그인 손님을 가입시킨다. 이름이 비어 있으면 "손님", 50자를 넘으면 앞 50자로 자른다.
     * 동시에 같은 제공자 계정으로 첫 로그인하면 tb_social_account 유니크 제약을 위반할 수 있다 —
     * 이 메서드는 잡지 않으므로, 동시 첫 로그인 경합 처리는 호출하는 auth 도메인이 담당한다.
     *
     * @return 생성된 회원 ID
     */
    Long registerSocialCustomer(SocialProvider provider, String providerUserId, String userName);
}
