package com.delivery.code;

import com.delivery.audit.service.AdminAuditService;
import com.delivery.code.service.CodeAdminService;
import com.delivery.code.service.ManagedCodeGroups;
import com.delivery.code.vo.CodeUpdateRequestVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.support.TestTags;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * 마지막 두 항목을 동시에 꺼도 하나는 남는지 확인한다. 커밋이 필요해 테스트 전용 묶음을 만들고 지운다.
 */
@SpringBootTest
@Tag(TestTags.INTEGRATION)
class CodeLastActiveConcurrencyIntegrationTest {

    private static final String GROUP = "IT_CONCURRENCY";

    @Autowired
    private CodeAdminService codeAdminService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private ManagedCodeGroups managedCodeGroups;

    @MockitoBean
    private AdminAuditService adminAuditService;

    @BeforeEach
    void setUp() {
        cleanUp();
        jdbcTemplate.update("INSERT INTO tb_code_group (group_code, group_name) VALUES (?, '동시성 테스트')", GROUP);
        jdbcTemplate.update("INSERT INTO tb_code (group_code, code, code_name, sort_order) "
                + "VALUES (?, 'A', '가', 1), (?, 'B', '나', 2)", GROUP, GROUP);
        when(managedCodeGroups.all()).thenReturn(List.of(GROUP));
        // 개수를 센 뒤 커밋하기 전에 머물게 해, 잠금이 없으면 두 요청이 모두 통과하게 만든다
        doAnswer(invocation -> {
            Thread.sleep(500);
            return null;
        }).when(adminAuditService).record(any(), any(), any());
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM tb_code WHERE group_code = ?", GROUP);
        jdbcTemplate.update("DELETE FROM tb_code_group WHERE group_code = ?", GROUP);
    }

    @Test
    void disablingLastTwoAtOnce_leavesOneActive() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<ErrorCode>> futures = new ArrayList<>();
        try {
            for (String code : List.of("A", "B")) {
                futures.add(executor.submit(() -> {
                    start.await();
                    try {
                        codeAdminService.updateCode(GROUP, code, new CodeUpdateRequestVo(null, false));
                        return null;
                    } catch (BusinessException e) {
                        return e.getErrorCode();
                    }
                }));
            }
            start.countDown();
            List<ErrorCode> results = new ArrayList<>();
            for (Future<ErrorCode> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }

            assertThat(results).containsExactlyInAnyOrder(null, ErrorCode.CODE_LAST_ACTIVE);
        } finally {
            executor.shutdownNow();
        }
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM tb_code WHERE group_code = ? AND use_yn = 'Y'", Long.class, GROUP)).isEqualTo(1);
    }
}
