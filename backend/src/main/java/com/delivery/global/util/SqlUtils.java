package com.delivery.global.util;

/**
 * SQL 검색 조건 유틸.
 */
public final class SqlUtils {

    private SqlUtils() {
    }

    /** ILIKE 부분 검색 패턴. 검색어의 '%'·'_'·'\\'는 글자 그대로 찾는다 (ESCAPE '\\'와 함께 쓴다). */
    public static String containsPattern(String keyword) {
        return "%" + keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
