package com.delivery.auth.vo;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.regex.Pattern;

/**
 * 로그인 시도 이력(tb_user_login_history)에 남길 요청 정보. 로그에는 남기지 않고 DB 이력에만 저장한다.
 */
public record LoginClientInfo(String clientIp, String userAgent) {

    /** tb_user_login_history.user_agent 컬럼 최대 길이. */
    private static final int USER_AGENT_MAX_LENGTH = 500;
    /** client_ip 컬럼 최대 길이. */
    private static final int IP_MAX_LENGTH = 45;
    private static final Pattern IP = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}|[0-9a-fA-F:.]*:[0-9a-fA-F:.]*");
    private static final String UNKNOWN_IP = "0.0.0.0";

    /**
     * 클라이언트 IP(getRemoteAddr — 믿는 프록시가 붙인 X-Forwarded-For가 반영됨, ADR 0044)와
     * User-Agent(500자 넘으면 자름)를 꺼낸다. IP 형식이 아니면 0.0.0.0으로 둔다.
     */
    public static LoginClientInfo from(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent != null && userAgent.length() > USER_AGENT_MAX_LENGTH) {
            userAgent = userAgent.substring(0, USER_AGENT_MAX_LENGTH);
        }
        return new LoginClientInfo(clientIp(request.getRemoteAddr()), userAgent);
    }

    /** 지금 처리 중인 요청의 정보. 요청 밖에서 부르면 예외. */
    public static LoginClientInfo current() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return from(attributes.getRequest());
        }
        throw new IllegalStateException("요청한 곳의 IP를 알 수 없어요");
    }

    /** 헤더에서 온 값이라 형식이 틀릴 수 있다. 그대로 저장하면 이력 저장이 실패해 로그인 잠금이 걸리지 않는다. */
    private static String clientIp(String remoteAddr) {
        boolean valid = remoteAddr != null && remoteAddr.length() <= IP_MAX_LENGTH && IP.matcher(remoteAddr).matches();
        return valid ? remoteAddr : UNKNOWN_IP;
    }
}
