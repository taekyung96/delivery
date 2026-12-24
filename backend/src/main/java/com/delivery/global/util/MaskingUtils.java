package com.delivery.global.util;

import java.util.Arrays;

/**
 * 화면에 보여줄 개인정보를 가리는 유틸 (ADR 0010 D3·D4). 운영자 사장님 목록·상세·로그인 기록,
 * 사장님 주문 화면, 가게 리뷰에서 쓴다.
 */
public final class MaskingUtils {

    private static final String MASKED_SEGMENT = "****";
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
        return email.charAt(0) + MASKED_SEGMENT + email.substring(at);
    }

    /** 이름의 첫 글자만 남긴다. 예: 김**. 글자 수를 알 수 없게 별표는 항상 2개다. */
    public static String maskName(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        return name.substring(0, name.offsetByCodePoints(0, 1)) + "**";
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

    /**
     * 주소를 길 이름까지만 남긴다. 숫자가 든 첫 토큰부터(상세 주소 포함) 버린다. 예: 테헤란로 ****.
     * 숫자가 든 토큰이 없으면 첫 토큰만 남긴다.
     *
     * @param address 주소. 상세 주소는 " · " 뒤에 붙어 있을 수 있다
     */
    public static String maskAddress(String address) {
        if (address == null) {
            return null;
        }
        String[] tokens = address.split("·", 2)[0].trim().split("\\s+");
        int end = 0;
        while (end < tokens.length && tokens[end].chars().noneMatch(Character::isDigit)) {
            end++;
        }
        if (end == tokens.length) {
            end = 1;
        }
        if (end == 0) {
            return MASKED_SEGMENT;
        }
        return String.join(" ", Arrays.copyOf(tokens, end)) + " " + MASKED_SEGMENT;
    }

    /**
     * 연락처의 가운데를 가린다. 하이픈이 없어도 된다. 예: 010-****-5678.
     *
     * @return phone이 null이면 null, 숫자가 9자리 미만이면 전부 가린다
     */
    public static String maskPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() < 9) {
            return MASKED_SEGMENT;
        }
        String prefix = digits.substring(0, digits.startsWith("02") ? 2 : 3);
        return prefix + "-" + MASKED_SEGMENT + "-" + digits.substring(digits.length() - 4);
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
