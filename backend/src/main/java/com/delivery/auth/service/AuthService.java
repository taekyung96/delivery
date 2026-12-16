package com.delivery.auth.service;

import com.delivery.auth.oauth.OAuthUserInfo;
import com.delivery.auth.vo.AuthLoginRequestVo;
import com.delivery.auth.vo.AuthTokens;

/**
 * 이메일 로그인, 간편 로그인, 토큰 재발급, 로그아웃.
 */
public interface AuthService {

    /** 이메일·비밀번호가 맞으면 토큰을 발급한다. 틀리면 LOGIN_FAILED (어느 쪽이 틀렸는지 알리지 않는다). */
    AuthTokens login(AuthLoginRequestVo request);

    /** 간편 로그인: 이미 연결된 회원이면 그대로, 처음이면 자동 가입한 뒤 토큰을 발급한다. */
    AuthTokens loginSocial(OAuthUserInfo info);

    /** Refresh 토큰을 교체하고 새 토큰을 발급한다. 재사용이 감지되면 그 회원의 토큰을 모두 폐기한다. */
    AuthTokens refresh(String refreshToken);

    /** Refresh 토큰을 폐기한다. 토큰이 없거나 모르는 토큰이면 아무것도 하지 않는다. */
    void logout(String refreshToken);
}
