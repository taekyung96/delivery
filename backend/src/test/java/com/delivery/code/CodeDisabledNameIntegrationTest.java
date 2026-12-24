package com.delivery.code;

import com.delivery.order.entity.OrderEntity;
import com.delivery.order.service.OrderService;
import com.delivery.support.AdminQueryIntegrationSupport;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 사용 안 함으로 바꾼 코드의 이름이 이미 고른 가게와 지난 주문에 그대로 보이는지 확인한다. 바꾼 값은 롤백된다.
 */
@Tag(TestTags.INTEGRATION)
class CodeDisabledNameIntegrationTest extends AdminQueryIntegrationSupport {

    @Autowired
    private OrderService orderService;

    private void disable(String groupCode, String code) {
        jdbcTemplate.update("UPDATE tb_code SET use_yn = 'N' WHERE group_code = ? AND code = ?", groupCode, code);
    }

    /** 가게·메뉴를 만들고 아직 저장하지 않은 결제 완료 주문을 돌려준다. */
    private OrderEntity paidOrder(Long ownerId) {
        Long storeId = createStore(ownerId, marker, "CHICKEN");
        Long menuId = jdbcTemplate.queryForObject(
                "INSERT INTO tb_menu (store_id, menu_name, menu_price) VALUES (?, '치킨', 20000) RETURNING menu_id",
                Long.class, storeId);
        return OrderEntity.createTest("IT-" + UUID.randomUUID().toString().substring(0, 20), ownerId,
                storeId, menuId, "치킨", 20000, List.of(), 3000, OffsetDateTime.now());
    }

    @Test
    void publicCodes_includeDisabledOneWithName() throws Exception {
        disable("STORE_CATEGORY", "CHICKEN");

        fetch(cookie(createOwner(marker), UserRole.OWNER), "/api/codes/STORE_CATEGORY")
                .andExpect(jsonPath("$.data[?(@.code=='CHICKEN')].codeName").value("치킨"))
                .andExpect(jsonPath("$.data[?(@.code=='CHICKEN')].use").value(false));
    }

    @Test
    void pastOrder_keepsDisabledRejectReason() throws Exception {
        Long ownerId = createOwner(marker);
        OrderEntity order = paidOrder(ownerId);
        order.reject("OUT_OF_STOCK", OffsetDateTime.now());
        entityManager.persist(order);
        disable("REJECT_REASON", "OUT_OF_STOCK");

        fetch(cookie(ownerId, UserRole.OWNER), "/api/owner/orders/{id}", order.getOrderId())
                .andExpect(jsonPath("$.data.cancelReasonLabel").value("재료 소진"));
        fetch(adminCookie(), "/api/admin/orders/{id}", order.getOrderId())
                .andExpect(jsonPath("$.data.progress[?(@.type=='CANCELED')].detail").value("재료 소진"));
    }

    @Test
    void storeWithDisabledCategory_canSaveOtherInfo_butCannotAddDisabledOne() throws Exception {
        Long ownerId = createOwner(marker);
        createStore(ownerId, marker, "CHICKEN");
        disable("STORE_CATEGORY", "CHICKEN");
        disable("STORE_CATEGORY", "PIZZA");

        save(ownerId, "\"CHICKEN\",\"KOREAN\"").andExpect(status().isOk());
        save(ownerId, "\"CHICKEN\",\"PIZZA\"").andExpect(status().isBadRequest());
        save(ownerId, "\"CHICKEN\",\"NOT_A_CODE\"").andExpect(status().isBadRequest());
        // 해제하고 저장한 뒤에는 다시 고를 수 없다
        save(ownerId, "\"KOREAN\"").andExpect(status().isOk());
        save(ownerId, "\"KOREAN\",\"CHICKEN\"").andExpect(status().isBadRequest());
        assertThat(jdbcTemplate.queryForObject("SELECT use_yn FROM tb_code WHERE group_code = 'STORE_CATEGORY' "
                + "AND code = 'CHICKEN'", String.class)).isEqualTo("N");
    }

    @Test
    void disabledRejectReason_cannotBePickedForNewReject() {
        Long ownerId = createOwner(marker);
        OrderEntity order = paidOrder(ownerId);
        entityManager.persist(order);
        disable("REJECT_REASON", "OUT_OF_STOCK");

        assertThatThrownBy(() -> orderService.reject(ownerId, order.getOrderId(), "OUT_OF_STOCK"))
                .hasMessage("거절 사유를 다시 선택해 주세요");
    }

    private org.springframework.test.web.servlet.ResultActions save(Long ownerId, String categories)
            throws Exception {
        return mockMvc.perform(put("/api/owner/store")
                .cookie(cookie(ownerId, UserRole.OWNER))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"storeName\":\"" + marker + "\",\"categoryCodes\":[" + categories
                        + "],\"minOrderAmount\":0,\"deliveryFee\":3000}"));
    }
}
