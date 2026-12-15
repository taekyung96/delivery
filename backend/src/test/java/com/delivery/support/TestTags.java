package com.delivery.support;

/**
 * 테스트 태그 상수. DB 등 외부 자원이 필요한 테스트를 구분하는 데 쓴다.
 */
public final class TestTags {

    /** 로컬 DB(Docker)가 떠 있어야 하는 통합 테스트. */
    public static final String INTEGRATION = "integration";

    private TestTags() {
    }
}
