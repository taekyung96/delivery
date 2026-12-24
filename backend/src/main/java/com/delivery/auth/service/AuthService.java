package com.delivery.auth.service;

import com.delivery.auth.oauth.OAuthUserInfo;
import com.delivery.auth.vo.AuthActivityResult;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthPasswordSetupInfoResponseVo;
import com.delivery.auth.vo.AuthPasswordSetupResponseVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.auth.vo.LoginResult;
import com.delivery.auth.vo.PasswordSetupTokenVo;

/**
 * 이메일 로그인, 간편 로그인, 토큰 재발급, 로그아웃, 비밀번호 설정 링크(S6).
 */
public interface AuthService {

    /**
     * 이메일·비밀번호가 맞으면 토큰을 발급한다. 틀리면 LOGIN_FAILED, 5회 연속 실패했거나 이미 잠겨 있으면
     * LOGIN_LOCKED를 던진다 (S1). 어느 쪽이 틀렸는지, 계정이 있는지는 알리지 않는다 (D1).
     * 비밀번호는 맞았지만 계정이 정지 상태면 ACCOUNT_SUSPENDED를 던진다 (A1) — 이때는 잠금 계산에 들어가지 않는다.
     */
    LoginResult login(AuthLoginRequestVo request, LoginClientInfo clientInfo);

    /**
     * 간편 로그인: 이미 연결된 회원이면 그대로, 처음이면 자동 가입한 뒤 토큰을 발급한다.
     * 정지된 손님이면 ACCOUNT_SUSPENDED를 던진다 — 호출하는 쪽(OAuth2LoginSuccessHandler)이 실패 리다이렉트로 처리한다 (A1).
     */
    AuthTokens loginSocial(OAuthUserInfo info, LoginClientInfo clientInfo);

    /**
     * Refresh 토큰을 교체하고 새 토큰을 발급한다. 재사용이 감지되면 그 회원의 토큰을 모두 폐기한다.
     * 정지된 회원이면 INVALID_REFRESH_TOKEN을 던진다 (A2).
     */
    AuthTokens refresh(String refreshToken);

    /** Refresh 토큰을 폐기한다. 토큰이 없거나 모르는 토큰이면 아무것도 하지 않는다. */
    void logout(String refreshToken);

    /**
     * 비밀번호를 바꾼다. 현재 비밀번호 확인(CURRENT_PASSWORD_MISMATCH) → 새 비밀번호가 현재와 같은지
     * (PASSWORD_SAME_AS_CURRENT) → 정책(PASSWORD_POLICY_VIOLATION) → 최근 3개 재사용(PASSWORD_REUSED) 순으로
     * 검사한다. 통과하면 기존 세션(이 요청의 세션 포함)을 모두 끊고 새 토큰을 발급한다 (A2·A3).
     * 현재 비밀번호 불일치는 로그인 이력에 남고, 최근 30분 안에 5번째 불일치면 로그인 잠금 우회(탈취한 세션
     * 쿠키로 현재 비밀번호를 대입하는 공격)를 막기 위해 토큰을 즉시 무효화하고 UNAUTHORIZED를 던진다.
     */
    AuthTokens changePassword(Long userId, String currentPassword, String newPassword, LoginClientInfo clientInfo);

    /** 회원의 Refresh 토큰을 모두 폐기한다 (계정 정지 등 다른 도메인에서 요청하는 전체 로그아웃). */
    void revokeAllTokens(Long userId);

    /**
     * 사장님 계정에 비밀번호 설정 링크 토큰을 새로 발급한다 (S6). 그 회원의 기존 미사용 토큰은 모두
     * 사용 처리한다. 원문 토큰은 저장하지 않으므로 호출하는 쪽이 바로 메일 링크에 담아야 한다.
     */
    PasswordSetupTokenVo issuePasswordSetupToken(Long userId);

    /** 비밀번호 설정 링크를 확인한다. 모르거나 만료·사용된 토큰이면 모두 INVALID_SETUP_TOKEN을 던진다. */
    AuthPasswordSetupInfoResponseVo getPasswordSetupInfo(String rawToken);

    /**
     * 토큰을 확인하고 새 비밀번호를 설정한다. 정책·재사용 검사는 UserService와 공유한다(A3·A4).
     * 로그인시키지 않는다 — 토큰을 사용 처리하고 그 회원의 Refresh 토큰을 모두 폐기한다.
     */
    AuthPasswordSetupResponseVo completePasswordSetup(String rawToken, String newPassword);

    /**
     * 인증이 모두 끝난 회원을 로그인시킨다: 성공 이력·마지막 로그인 일시를 남기고 토큰을 발급한다.
     * 2차 인증 대상은 코드까지 통과한 뒤에만 부른다 (T5).
     */
    AuthTokens completeLogin(Long userId, String userEmailHash, LoginClientInfo clientInfo);

    /**
     * 운영자가 화면을 사용했음을 남기고 Access 토큰만 새로 만든다. Refresh 토큰은 바꾸지 않는다.
     * 폐기·만료됐거나 기준 시간이 지난 세션이면 INVALID_REFRESH_TOKEN.
     */
    AuthActivityResult recordActivity(Long userId, String refreshToken);

    /** 만료된 Refresh 토큰과 비밀번호 설정 토큰을 지운다. */
    void deleteExpiredTokens();
}
