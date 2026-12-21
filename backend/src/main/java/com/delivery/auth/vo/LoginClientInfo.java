package com.delivery.auth.vo;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 로그인 시도 이력(tb_user_login_history)에 남길 요청 정보. 로그에는 남기지 않고 DB 이력에만 저장한다.
 */
public record LoginClientInfo(String clientIp, String userAgent) {

    /** tb_user_login_history.user_agent 컬럼 최대 길이. */
    private static final int USER_AGENT_MAX_LENGTH = 500;

    /**
     * 클라이언트 IP(getRemoteAddr — forward-headers-strategy: framework라 프록시 뒤에서도
     * X-Forwarded-For가 반영됨)와 User-Agent(500자 넘으면 자름)를 꺼낸다.
     */
    public static LoginClientInfo from(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent != null && userAgent.length() > USER_AGENT_MAX_LENGTH) {
            userAgent = userAgent.substring(0, USER_AGENT_MAX_LENGTH);
        }
        return new LoginClientInfo(request.getRemoteAddr(), userAgent);
    }
}
