package com.delivery.auth.service;

import com.delivery.auth.vo.AuthOtpConfirmResult;
import com.delivery.auth.vo.AuthOtpSetupResponseVo;
import com.delivery.auth.vo.AuthTokens;
import com.delivery.auth.vo.LoginClientInfo;

/**
 * 운영자 2차 인증(ADR 0033). pendingToken을 받는 메서드는 비밀번호만 통과한 상태에서 부르며,
 * 토큰이 없거나 만료됐거나 낡았으면 OTP_SESSION_EXPIRED.
 */
public interface AdminOtpService {

    /** 인증 앱 코드를 확인하고 로그인시킨다. */
    AuthTokens verify(String pendingToken, String code, LoginClientInfo clientInfo);

    /** 복구 코드를 쓰고, 인증 앱을 새로 연결할 수 있는 임시 토큰을 돌려준다. 로그인은 아니다 (T8). */
    String recover(String pendingToken, String recoveryCode, LoginClientInfo clientInfo);

    /** 새 비밀키를 만든다. 연결이 없거나 복구 코드로 통과한 경우만 된다. */
    AuthOtpSetupResponseVo setup(String pendingToken, LoginClientInfo clientInfo);

    /** 새 비밀키의 코드를 확인해 연결을 마치고 로그인시킨다. */
    AuthOtpConfirmResult confirmSetup(String pendingToken, String code, LoginClientInfo clientInfo);

    boolean isRegistered(Long userId);

    /** 로그인한 운영자의 연결 준비. 이미 연결돼 있으면 FORBIDDEN (T10). */
    AuthOtpSetupResponseVo setupLoggedIn(Long userId, LoginClientInfo clientInfo);

    /** 로그인한 운영자의 연결 완료. 세션은 그대로 둔다 (T9). */
    AuthOtpConfirmResult confirmLoggedIn(Long userId, String code, LoginClientInfo clientInfo);
}
