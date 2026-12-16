package com.delivery.member.service;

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
}
