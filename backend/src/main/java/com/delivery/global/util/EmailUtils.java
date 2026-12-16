package com.delivery.global.util;

import java.util.Locale;

/**
 * 이메일 관련 유틸.
 */
public final class EmailUtils {

    private EmailUtils() {
    }

    /** 해시 전 정규화. 안 하면 A@test.com과 a@test.com이 다른 회원이 된다 (ADR 0010). */
    public static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
