package com.delivery.order.service.impl;

import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuOptionGroupResponseVo;
import com.delivery.menu.vo.MenuOptionResponseVo;
import com.delivery.order.vo.OrderCartItemRequestVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 장바구니 금액 계산과 옵션 확인 규칙.
 */
class OrderPricerTest {

    /** 맛(필수 1개): 11 보통, 12 매운(+500), 13 품절 / 토핑(선택 최대 2개): 21(+1000), 22(+1500), 23(+300). */
    private static final List<MenuOptionGroupResponseVo> GROUPS = List.of(
            new MenuOptionGroupResponseVo(1L, "맛", true, 1, List.of(
                    new MenuOptionResponseVo(11L, "보통맛", 0, false),
                    new MenuOptionResponseVo(12L, "매운맛", 500, false),
                    new MenuOptionResponseVo(13L, "순한맛", 0, true))),
            new MenuOptionGroupResponseVo(2L, "토핑", false, 2, List.of(
                    new MenuOptionResponseVo(21L, "치즈", 1000, false),
                    new MenuOptionResponseVo(22L, "떡", 1500, false),
                    new MenuOptionResponseVo(23L, "파", 300, false))));

    private static OrderPricer.Line price(boolean soldOut, Long menuId, int quantity, List<Long> optionIds) {
        MenuService menuService = mock(MenuService.class);
        when(menuService.findCustomerMenus(1L)).thenReturn(List.of(
                new MenuItemResponseVo(100L, null, "양념치킨", null, 18000, soldOut, false, null, GROUPS)));
        return new OrderPricer(menuService)
                .price(1L, List.of(new OrderCartItemRequestVo(menuId, optionIds, quantity)))
                .getFirst();
    }

    @Test
    void addsOptionAmounts_andMultipliesQuantity() {
        OrderPricer.Line line = price(false, 100L, 2, List.of(21L, 12L));

        assertThat(line.unavailableReason()).isNull();
        assertThat(line.amount()).isEqualTo((18000 + 500 + 1000) * 2);
        assertThat(line.options()).extracting("optionName").containsExactly("매운맛", "치즈");
    }

    static Stream<List<Long>> invalidOptions() {
        return Stream.of(
                List.of(),                  // 필수 그룹을 고르지 않음
                List.of(11L, 12L),          // 1개만 고르는 그룹에서 2개
                List.of(13L),               // 품절 선택지
                List.of(11L, 21L, 22L, 23L), // 최대 2개인 그룹에서 3개
                List.of(11L, 99L),          // 이 메뉴에 없는 선택지
                List.of(11L, 21L, 21L));    // 같은 선택지 두 번
    }

    @ParameterizedTest
    @MethodSource("invalidOptions")
    void invalidOptions_areNotPriced(List<Long> optionIds) {
        OrderPricer.Line line = price(false, 100L, 1, optionIds);

        assertThat(line.unavailableReason()).isNotNull();
        assertThat(line.amount()).isZero();
    }

    @Test
    void soldOutOrMissingMenu_isNotPriced() {
        assertThat(price(true, 100L, 1, List.of(11L)).unavailableReason()).isEqualTo("품절된 메뉴예요");
        assertThat(price(false, 999L, 1, List.of()).amount()).isZero();
    }

    @Test
    void forCustomer_marksSoldOut_whenRequiredGroupHasNoChoice() {
        MenuOptionGroupResponseVo empty = new MenuOptionGroupResponseVo(1L, "맛", true, 1,
                List.of(new MenuOptionResponseVo(13L, "순한맛", 0, true)));
        MenuItemResponseVo menu = new MenuItemResponseVo(1L, null, "메뉴", null, 1000, false, false, null,
                List.of(empty));

        assertThat(menu.forCustomer().soldOut()).isTrue();
    }
}
