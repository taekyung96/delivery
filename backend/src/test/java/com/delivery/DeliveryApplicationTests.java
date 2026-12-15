package com.delivery;

import com.delivery.support.TestTags;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 전체 컨텍스트 로딩 테스트. DB 연결이 필요해 로컬 DB(Docker)가 떠 있어야 한다.
 */
@SpringBootTest
@Tag(TestTags.INTEGRATION)
class DeliveryApplicationTests {

    @Test
    void contextLoads() {
    }
}
