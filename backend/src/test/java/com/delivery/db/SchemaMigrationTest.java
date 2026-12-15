package com.delivery.db;

import com.delivery.support.TestTags;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Flyway 마이그레이션 적용 결과를 검증한다. 테이블 목록, 코멘트 누락, 코드 초기 데이터, 주요 CHECK 제약.
 * 로컬 DB(Docker)가 떠 있어야 한다.
 */
@SpringBootTest
@Tag(TestTags.INTEGRATION)
class SchemaMigrationTest {

    /** public 스키마의 일반 테이블 중 Flyway 이력 테이블을 뺀 목록을 조회하는 조건. */
    private static final String USER_TABLE_CONDITION = """
            n.nspname = 'public' AND c.relkind = 'r'
              AND c.relname <> 'flyway_schema_history'
            """;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void tables_allCreated() {
        List<String> tables = jdbcTemplate.queryForList("""
                SELECT c.relname
                FROM pg_class c
                JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE \s""" + USER_TABLE_CONDITION, String.class);

        assertThat(tables).containsExactlyInAnyOrder(
                "attach_file_group", "attach_file",
                "member", "social_account", "refresh_token",
                "code_group", "code",
                "store", "menu",
                "customer_order", "order_item", "payment",
                "shedlock");
    }

    @Test
    void tables_allHaveComment() {
        List<String> tablesWithoutComment = jdbcTemplate.queryForList("""
                SELECT c.relname
                FROM pg_class c
                JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE \s""" + USER_TABLE_CONDITION + """
                  AND obj_description(c.oid, 'pg_class') IS NULL
                """, String.class);

        assertThat(tablesWithoutComment).isEmpty();
    }

    @Test
    void columns_allHaveComment() {
        List<String> columnsWithoutComment = jdbcTemplate.queryForList("""
                SELECT c.relname || '.' || a.attname
                FROM pg_class c
                JOIN pg_namespace n ON n.oid = c.relnamespace
                JOIN pg_attribute a ON a.attrelid = c.oid
                WHERE \s""" + USER_TABLE_CONDITION + """
                  AND a.attnum > 0 AND NOT a.attisdropped
                  AND col_description(c.oid, a.attnum) IS NULL
                """, String.class);

        assertThat(columnsWithoutComment).isEmpty();
    }

    @Test
    void codes_seeded() {
        Map<String, Long> countByGroup = jdbcTemplate.queryForList("""
                        SELECT group_code, count(*) AS cnt
                        FROM code
                        WHERE use_yn = 'Y'
                        GROUP BY group_code
                        """)
                .stream()
                .collect(Collectors.toMap(
                        row -> (String) row.get("group_code"),
                        row -> ((Number) row.get("cnt")).longValue()));

        assertThat(countByGroup).containsExactlyInAnyOrderEntriesOf(Map.of(
                "CANCEL_REASON", 5L,
                "REJECT_REASON", 5L,
                "STORE_CATEGORY", 8L));
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM code_group", Long.class))
                .isEqualTo(3L);
    }

    /** 총액이 메뉴 금액 + 배달팁과 다르면 DB가 저장을 거부해야 한다. 테스트 데이터는 트랜잭션 롤백으로 지운다. */
    @Test
    @Transactional
    void customerOrder_totalAmountMismatch_rejected() {
        Long ownerId = jdbcTemplate.queryForObject(
                "INSERT INTO member (nickname, role) VALUES ('사장님', 'OWNER') RETURNING id", Long.class);
        Long customerId = jdbcTemplate.queryForObject(
                "INSERT INTO member (nickname, role) VALUES ('손님', 'CUSTOMER') RETURNING id", Long.class);
        Long storeId = jdbcTemplate.queryForObject("""
                INSERT INTO store (owner_id, name, category_code, min_order_amount, delivery_fee)
                VALUES (?, '테스트 가게', 'KOREAN', 10000, 3000) RETURNING id
                """, Long.class, ownerId);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO customer_order (order_no, member_id, store_id, menu_amount, delivery_fee, total_amount,
                                            receiver_phone_enc, delivery_address_enc)
                VALUES ('TEST-0001', ?, ?, 15000, 3000, 99999, 'v1:test', 'v1:test')
                """, customerId, storeId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("customer_order_total_amount_ck");
    }

    /** 사용 여부 컬럼에는 'Y'·'N' 외의 값을 넣을 수 없어야 한다. */
    @Test
    @Transactional
    void code_invalidUseYn_rejected() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO code (group_code, code, code_name, use_yn)
                VALUES ('CANCEL_REASON', 'TEST', '테스트', 'X')
                """))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("code_use_yn_ck");
    }
}
