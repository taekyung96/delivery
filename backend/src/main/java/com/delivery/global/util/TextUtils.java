package com.delivery.global.util;

/**
 * 입력 문자열을 다듬는 유틸과 여러 요청이 함께 쓰는 입력 형식.
 */
public final class TextUtils {

    /** 전화번호 형식. 하이픈은 없어도 된다. */
    public static final String PHONE_PATTERN = "^0\\d{1,2}-?\\d{3,4}-?\\d{4}$";

    private TextUtils() {
    }

    /** 앞뒤 공백을 떼고, 남은 글자가 없으면 null을 돌려준다. */
    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
