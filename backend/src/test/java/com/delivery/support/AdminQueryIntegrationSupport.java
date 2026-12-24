package com.delivery.support;

import com.delivery.auth.jwt.JwtProvider;
import com.delivery.global.config.ClockConfig;
import com.delivery.user.entity.UserRole;
import com.delivery.user.service.UserService;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * 조회 API 통합 테스트의 공통 준비. 만든 데이터는 테스트가 끝나면 롤백된다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class AdminQueryIntegrationSupport {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected UserService userService;

    @Autowired
    protected JwtProvider jwtProvider;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected EntityManager entityManager;

    protected final LocalDate today = LocalDate.now(ClockConfig.SERVICE_ZONE);

    /** 다른 로컬 데이터와 겹치지 않는 검색어. */
    protected final String marker = "it" + UUID.randomUUID().toString().substring(0, 8);

    protected Long createOwner(String name) {
        return userService.createOwnerWithPassword(UUID.randomUUID() + "@test.com", "OwnerPass1!", name).userId();
    }

    /** StoreService의 생성은 별도 트랜잭션이라 롤백되는 테스트에서는 직접 넣는다. */
    protected Long createStore(Long ownerId, String storeName, String... categories) {
        Long storeId = jdbcTemplate.queryForObject("""
                INSERT INTO tb_store (owner_user_id, store_name, min_order_amount, delivery_fee)
                VALUES (?, ?, 0, 3000) RETURNING store_id
                """, Long.class, ownerId, storeName);
        for (String category : categories) {
            jdbcTemplate.update("INSERT INTO tb_store_category (store_id, category_code) VALUES (?, ?)", storeId,
                    category);
        }
        return storeId;
    }

    protected Cookie cookie(Long userId, UserRole role) {
        return new Cookie("ACCESS_TOKEN", jwtProvider.createAccessToken(userId, role, false));
    }

    protected Cookie adminCookie() {
        String email = UUID.randomUUID() + "@admin.test";
        userService.createAdminIfAbsent(email, "AdminPass1!");
        Long adminId = userService.findCredentialByEmail(email).orElseThrow().userId();
        return cookie(adminId, UserRole.ADMIN);
    }

    /** JPA로 만든 데이터를 DB에 반영하고 다시 읽게 한 뒤 GET 요청을 보낸다. */
    protected ResultActions fetch(Cookie access, String url, Object... variables) throws Exception {
        entityManager.flush();
        entityManager.clear();
        return mockMvc.perform(get(url, variables).cookie(access));
    }
}
