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
                "tb_attach_file_group", "tb_attach_file",
                "tb_user", "tb_user_address", "tb_social_account", "tb_refresh_token",
                "tb_user_login_history", "tb_password_setup_token", "tb_user_password_history",
                "tb_mail_template", "tb_mail_send_history",
                "tb_mail_template_variable", "tb_mail_campaign", "tb_mail_campaign_recipient",
                "tb_code_group", "tb_code",
                "tb_store", "tb_menu", "tb_menu_category", "tb_idempotency_key",
                "tb_menu_option_group", "tb_menu_option", "tb_order_item_option",
                "tb_order", "tb_order_item", "tb_payment", "tb_review",
                "tb_shedlock", "tb_store_category",
                "tb_system_setting", "tb_admin_audit_log", "tb_notice", "tb_notice_read",
                "tb_user_otp", "tb_user_otp_recovery_code",
                "tb_admin_menu_group", "tb_admin_menu", "tb_admin_role", "tb_admin_role_menu",
                "tb_admin_allowed_ip", "tb_owner_download_log");
        // 라이브러리 소유 flyway_schema_history를 뺀 앱 테이블은 전부 tb_ 접두어를 쓴다 (N1)
        assertThat(tables).allMatch(name -> name.startsWith("tb_"));
    }

    /** 메일 템플릿 낙관적 락·테스트 발송 구분·기간 조회 인덱스 (V12). */
    @Test
    void mailTables_haveVersionTestFlagAndSentAtIndex() {
        assertThat(jdbcTemplate.queryForList("""
                SELECT table_name || '.' || column_name FROM information_schema.columns
                WHERE (table_name, column_name) IN (('tb_mail_template', 'version'), ('tb_mail_send_history', 'test_yn'))
                """, String.class)).hasSize(2);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE indexname = 'idx_tb_mail_send_history_sent_at'", Long.class))
                .isEqualTo(1);
    }

    /** 로그인 이력·주문 기간 조회 인덱스 (V14). */
    @Test
    void periodQueries_haveIndexes() {
        assertThat(jdbcTemplate.queryForObject("""
                SELECT count(*) FROM pg_indexes WHERE indexname IN ('idx_tb_user_login_history_created_at',
                    'idx_tb_order_created_at', 'idx_tb_order_store_id_paid_at')
                """, Long.class)).isEqualTo(3);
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
                        FROM tb_code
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
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tb_code_group", Long.class))
                .isEqualTo(3L);
    }

    /** 총액이 메뉴 금액 + 배달팁과 다르면 DB가 저장을 거부해야 한다. 테스트 데이터는 트랜잭션 롤백으로 지운다. */
    @Test
    @Transactional
    void order_totalAmountMismatch_rejected() {
        Long ownerId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_user (user_name, user_role) VALUES ('사장님', 'OWNER') RETURNING user_id", Long.class);
        Long customerId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_user (user_name, user_role) VALUES ('손님', 'CUSTOMER') RETURNING user_id", Long.class);
        Long storeId = jdbcTemplate.queryForObject("""
                INSERT INTO tb_store (owner_user_id, store_name, min_order_amount, delivery_fee)
                VALUES (?, '테스트 가게', 10000, 3000) RETURNING store_id
                """, Long.class, ownerId);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO tb_order (order_no, user_id, store_id, menu_amount, delivery_fee, total_amount,
                                       receiver_phone_enc, delivery_address_enc)
                VALUES ('TEST-0001', ?, ?, 15000, 3000, 99999, 'v1:test', 'v1:test')
                """, customerId, storeId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("tb_order_total_amount_ck");
    }

    /** 사용 여부 컬럼에는 'Y'·'N' 외의 값을 넣을 수 없어야 한다. */
    @Test
    @Transactional
    void code_invalidUseYn_rejected() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO tb_code (group_code, code, code_name, use_yn)
                VALUES ('CANCEL_REASON', 'TEST', '테스트', 'X')
                """))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("tb_code_use_yn_ck");
    }

    /** open_yn·sold_out_yn·signature_yn·revoked_yn은 boolean이 아니라 char(1) Y/N으로 바뀌어야 한다 (N6). */
    @Test
    void booleanColumns_convertedToYnChar1() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                SELECT c.relname AS table_name, a.attname AS column_name, format_type(a.atttypid, a.atttypmod) AS type
                FROM pg_class c
                JOIN pg_namespace n ON n.oid = c.relnamespace
                JOIN pg_attribute a ON a.attrelid = c.oid
                WHERE n.nspname = 'public' AND a.attnum > 0 AND NOT a.attisdropped
                  AND (
                    (c.relname = 'tb_store' AND a.attname = 'open_yn') OR
                    (c.relname = 'tb_menu' AND a.attname IN ('sold_out_yn', 'signature_yn')) OR
                    (c.relname = 'tb_refresh_token' AND a.attname = 'revoked_yn')
                  )
                """);

        assertThat(rows).hasSize(4);
        assertThat(rows).allMatch(row -> "character(1)".equals(row.get("type")));
    }

    /** 변환된 Y/N 컬럼에는 'Y'·'N' 외의 값을 넣을 수 없어야 한다. */
    @Test
    @Transactional
    void store_invalidOpenYn_rejected() {
        Long ownerId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_user (user_name, user_role) VALUES ('사장님', 'OWNER') RETURNING user_id", Long.class);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO tb_store (owner_user_id, store_name, open_yn)
                VALUES (?, '테스트 가게', 'X')
                """, ownerId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("tb_store_open_yn_ck");
    }

    /** login_type에는 EMAIL·KAKAO·NAVER·GOOGLE 외의 값을 넣을 수 없어야 한다 (V3). */
    @Test
    @Transactional
    void loginHistory_invalidLoginType_rejected() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO tb_user_login_history (login_type, success_yn, client_ip)
                VALUES ('FACEBOOK', 'Y', '127.0.0.1')
                """))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("tb_user_login_history_login_type_ck");
    }

    /** tb_user.password_change_required_yn도 다른 _yn 컬럼처럼 Y·N만 허용해야 한다 (V3). */
    @Test
    @Transactional
    void user_invalidPasswordChangeRequiredYn_rejected() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO tb_user (user_name, user_role, password_change_required_yn)
                VALUES ('테스트', 'OWNER', 'X')
                """))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("tb_user_password_change_required_yn_ck");
    }

    /** tb_user.user_status는 ACTIVE·SUSPENDED만 허용해야 한다 (V4, A1). */
    @Test
    @Transactional
    void user_invalidUserStatus_rejected() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO tb_user (user_name, user_role, user_status)
                VALUES ('테스트', 'OWNER', 'DELETED')
                """))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("tb_user_user_status_ck");
    }

    /** 사장님 1명당 가게 1개 (V7, D2) — 같은 owner_user_id로 2번째 가게를 만들 수 없어야 한다. */
    @Test
    @Transactional
    void store_duplicateOwner_rejectedByUniqueConstraint() {
        Long ownerId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_user (user_name, user_role) VALUES ('사장님', 'OWNER') RETURNING user_id", Long.class);
        jdbcTemplate.update("""
                INSERT INTO tb_store (owner_user_id, store_name)
                VALUES (?, '1번 가게')
                """, ownerId);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO tb_store (owner_user_id, store_name)
                VALUES (?, '2번 가게')
                """, ownerId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("tb_store_owner_user_id_uk");
    }
}
