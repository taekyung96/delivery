package com.delivery.user.service;

import com.delivery.user.entity.SocialProvider;
import com.delivery.user.vo.UserAuthStatusVo;
import com.delivery.user.vo.UserCredentialVo;
import com.delivery.user.vo.UserSummaryVo;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 회원 등록·조회.
 */
public interface UserService {

    /** 사장님 계정을 등록한다. 같은 이메일(대소문자·공백 무시)이 있으면 DUPLICATE_EMAIL, 비밀번호가 72바이트를 넘으면 INVALID_INPUT. */
    OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request);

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

    /** 로그인 성공 시각을 기록한다. 회원이 없으면 아무것도 하지 않는다. */
    void updateLastLoginAt(Long userId, OffsetDateTime at);

    /**
     * 비밀번호를 바꾼다. 새 비밀번호를 적용하고 이력 1건을 남긴다 (A2·A3). 현재 비밀번호 확인·정책 검사·재사용 검사는
     * 호출하는 쪽(auth 도메인, BCrypt 비교가 필요해서)에서 미리 끝내고 인코딩된 새 비밀번호만 넘긴다.
     */
    void changePassword(Long userId, String encodedPassword, OffsetDateTime at);

    /** 최근 비밀번호 해시 3개(최신순) — 재사용 금지(A3) 검사용. */
    List<String> findRecentPasswordHashes(Long userId);

    /** 사장님 계정을 정지한다. 대상이 사장님이 아니거나 운영자 자신이면 FORBIDDEN, 없으면 NOT_FOUND (A1). */
    void suspend(Long adminUserId, Long targetUserId, OffsetDateTime at);

    /** 정지를 해제한다. 대상이 사장님이 아니면 FORBIDDEN, 없으면 NOT_FOUND. */
    void activate(Long targetUserId);

    /**
     * 간편 로그인 손님을 가입시킨다. 이름이 비어 있으면 "손님", 50자를 넘으면 앞 50자로 자른다.
     * 동시에 같은 제공자 계정으로 첫 로그인하면 tb_social_account 유니크 제약을 위반할 수 있다 —
     * 이 메서드는 잡지 않으므로, 동시 첫 로그인 경합 처리는 호출하는 auth 도메인이 담당한다.
     *
     * @return 생성된 회원 ID
     */
    Long registerSocialCustomer(SocialProvider provider, String providerUserId, String userName);
}
