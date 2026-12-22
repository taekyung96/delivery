package com.delivery.store;

import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuSaveRequestVo;
import com.delivery.support.AdminQueryIntegrationSupport;
import com.delivery.support.TestTags;
import com.delivery.user.entity.UserRole;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 운영자 가게 API를 실제 DB로 확인한다.
 */
@Tag(TestTags.INTEGRATION)
class StoreAdminIntegrationTest extends AdminQueryIntegrationSupport {

    @Autowired
    private MenuService menuService;

    @Test
    void list_countsMenusWithoutMultiplyingByCategories() throws Exception {
        Long ownerId = createOwner("사장" + marker);
        Long storeId = createStore(ownerId, marker + " 치킨", "CHICKEN", "SNACK");
        menuService.createMenu(ownerId, new MenuSaveRequestVo("후라이드", null, 15000L, null, null));
        menuService.createMenu(ownerId, new MenuSaveRequestVo("양념", null, 16000L, null, null));
        Long deleted = menuService.createMenu(ownerId, new MenuSaveRequestVo("삭제", null, 1000L, null, null)).menuId();
        menuService.deleteMenu(ownerId, deleted);

        fetch(adminCookie(), "/api/admin/stores?q={q}", marker)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].menuCount").value(2))
                .andExpect(jsonPath("$.data.items[0].categoryCodes", contains("CHICKEN", "SNACK")))
                .andExpect(jsonPath("$.data.counts.closed").value(1))
                .andExpect(jsonPath("$.data.counts.open").value(0));
        // 사장님 이름 검색, 상태 필터는 건수에 걸리지 않는다
        fetch(adminCookie(), "/api/admin/stores?q={q}&status=OPEN", "사장" + marker)
                .andExpect(jsonPath("$.data.totalCount").value(0))
                .andExpect(jsonPath("$.data.counts.all").value(1));

        fetch(adminCookie(), "/api/admin/stores/{id}", storeId)
                .andExpect(jsonPath("$.data.storeName").value(marker + " 치킨"))
                .andExpect(jsonPath("$.data.ownerName").value("사장" + marker))
                .andExpect(jsonPath("$.data.menus.length()").value(2))
                .andExpect(jsonPath("$.data.recentOrders.length()").value(0));
    }

    @Test
    void get_missingStoreAndOwnerAccess() throws Exception {
        fetch(adminCookie(), "/api/admin/stores/{id}", -1)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("STORE_NOT_FOUND"));
        fetch(cookie(createOwner(marker), UserRole.OWNER), "/api/admin/stores")
                .andExpect(status().isForbidden());
    }
}
