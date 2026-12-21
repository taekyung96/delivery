package com.delivery.global.util;

/**
 * 화면에 보여줄 개인정보를 가리는 유틸 (ADR 0010 D3·D4). 운영자 사장님 목록·상세·로그인 기록에서 쓴다.
 */
public final class MaskingUtils {

    private static final String MASKED_EMAIL_SEGMENT = "****";
    private static final String MASKED_IP_SEGMENT = "**";
    private static final int IPV6_VISIBLE_GROUPS = 4;

    private MaskingUtils() {
    }

    /**
     * 이메일을 "앞 1글자 + **** + @도메인" 형태로 가린다 (D3). 예: m****@naver.com.
     *
     * @return email이 null이거나 '@'가 없으면(이메일 형식이 아니면) 그대로 돌려준다
     */
    public static String maskEmail(String email) {
        if (email == null) {
            return null;
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return email;
        }
        return email.charAt(0) + MASKED_EMAIL_SEGMENT + email.substring(at);
    }

    /**
     * IP를 가린다 (D4). IPv4는 앞 2칸만(211.36.**.**), IPv6은 앞 4그룹만 보여주고 나머지는 가린다.
     *
     * @return ip가 null이거나 알 수 없는 형식이면 그대로 돌려준다
     */
    public static String maskIp(String ip) {
        if (ip == null) {
            return null;
        }
        if (ip.contains(":")) {
            return maskIpv6(ip);
        }
        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return ip;
        }
        return parts[0] + "." + parts[1] + "." + MASKED_IP_SEGMENT + "." + MASKED_IP_SEGMENT;
    }

    private static String maskIpv6(String ip) {
        String[] groups = ip.split(":");
        int shown = Math.min(IPV6_VISIBLE_GROUPS, groups.length);
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < shown; i++) {
            if (i > 0) {
                result.append(':');
            }
            result.append(groups[i]);
        }
        return result.append("::").toString();
    }
}
