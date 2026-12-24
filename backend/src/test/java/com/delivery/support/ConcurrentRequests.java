package com.delivery.support;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** 동시 요청 테스트 도구. */
public final class ConcurrentRequests {

    public interface Request {
        MvcResult perform() throws Exception;
    }

    private ConcurrentRequests() {
    }

    public static CompletableFuture<MvcResult> async(Request request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return request.perform();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** tb_order UPDATE가 잠금을 기다리는 세션이 count개가 될 때까지 기다린다. */
    public static void awaitBlockedOrderUpdates(JdbcTemplate jdbcTemplate, int count) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            // pg_stat_activity는 트랜잭션 안에서 처음 읽은 값을 유지하므로 매번 비운다
            jdbcTemplate.execute("SELECT pg_stat_clear_snapshot()");
            Integer blocked = jdbcTemplate.queryForObject("""
                    SELECT count(*) FROM pg_stat_activity
                    WHERE datname = current_database() AND wait_event_type = 'Lock'
                      AND query ILIKE 'update tb_order %'
                    """, Integer.class);
            if (blocked != null && blocked >= count) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("두 요청이 저장 대기 상태가 되지 않았어요");
    }
}
