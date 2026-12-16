package com.delivery.member.service;

import com.delivery.member.entity.SocialProvider;
import com.delivery.member.vo.MemberCredentialVo;
import com.delivery.member.vo.MemberSummaryVo;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;

import java.util.Optional;

/**
 * 회원 등록·조회.
 */
public interface MemberService {

    /** 사장님 계정을 등록한다. 같은 이메일(대소문자·공백 무시)이 있으면 DUPLICATE_EMAIL, 비밀번호가 72바이트를 넘으면 INVALID_INPUT. */
    OwnerRegisterResponseVo registerOwner(OwnerRegisterRequestVo request);

    /** 같은 이메일 회원이 없을 때만 운영자 계정을 만든다. 비밀번호가 72바이트를 넘으면 INVALID_INPUT. */
    void createAdminIfAbsent(String email, String rawPassword);

    /** 비밀번호가 있는(이메일 로그인) 회원의 로그인 검증 정보. */
    Optional<MemberCredentialVo> findCredentialByEmail(String email);

    /** 회원 요약 정보. 없으면 빈 값 — 예외는 호출하는 쪽이 자기 트랜잭션 안에서 던진다. */
    Optional<MemberSummaryVo> findSummary(Long memberId);

    /** 간편 로그인으로 연결된 회원 ID. 없으면 빈 값. */
    Optional<Long> findMemberIdBySocial(SocialProvider provider, String providerUserId);

    /**
     * 간편 로그인 손님을 가입시킨다. 닉네임이 비어 있으면 "손님", 50자를 넘으면 앞 50자로 자른다.
     * 동시에 같은 제공자 계정으로 첫 로그인하면 social_account 유니크 제약을 위반할 수 있다 —
     * 이 메서드는 잡지 않으므로, 동시 첫 로그인 경합 처리는 호출하는 auth 도메인이 담당한다.
     *
     * @return 생성된 회원 ID
     */
    Long registerSocialCustomer(SocialProvider provider, String providerUserId, String nickname);
}
