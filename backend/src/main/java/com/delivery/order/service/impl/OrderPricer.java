package com.delivery.order.service.impl;

import com.delivery.menu.service.MenuService;
import com.delivery.menu.vo.MenuItemResponseVo;
import com.delivery.menu.vo.MenuOptionGroupResponseVo;
import com.delivery.menu.vo.MenuOptionResponseVo;
import com.delivery.order.entity.OrderItemOptionEntity.SelectedOption;
import com.delivery.order.vo.OrderCartItemRequestVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 장바구니 줄을 지금 메뉴와 맞춰 보고 금액을 계산한다. 금액 미리보기와 주문 만들기가 함께 쓴다.
 */
@Component
@RequiredArgsConstructor
class OrderPricer {

    private static final String MENU_GONE = "지금은 주문할 수 없는 메뉴예요";
    private static final String MENU_SOLD_OUT = "품절된 메뉴예요";
    private static final String OPTION_CHANGED = "옵션이 바뀌었어요. 다시 담아 주세요";

    private final MenuService menuService;

    /**
     * 계산한 장바구니 1줄.
     *
     * @param menu              지금 메뉴. 지워졌거나 다른 가게 메뉴면 null
     * @param unavailableReason 주문할 수 없는 이유. 주문할 수 있으면 null
     */
    record Line(OrderCartItemRequestVo request, MenuItemResponseVo menu, List<SelectedOption> options,
            String unavailableReason) {

        long amount() {
            if (unavailableReason != null) {
                return 0;
            }
            return (menu.menuPrice() + options.stream().mapToLong(SelectedOption::extraAmount).sum())
                    * request.quantity();
        }
    }

    List<Line> price(Long storeId, List<OrderCartItemRequestVo> items) {
        Map<Long, MenuItemResponseVo> menus = menuService.findCustomerMenus(storeId).stream()
                .collect(Collectors.toMap(MenuItemResponseVo::menuId, Function.identity()));
        return items.stream().map(item -> toLine(item, menus.get(item.menuId()))).toList();
    }

    private static Line toLine(OrderCartItemRequestVo item, MenuItemResponseVo menu) {
        if (menu == null) {
            return new Line(item, null, List.of(), MENU_GONE);
        }
        Set<Long> remaining = new HashSet<>(item.menuOptionIds());
        boolean valid = remaining.size() == item.menuOptionIds().size();
        List<SelectedOption> selected = new ArrayList<>();
        for (MenuOptionGroupResponseVo group : menu.optionGroups()) {
            int count = 0;
            for (MenuOptionResponseVo option : group.options()) {
                if (remaining.remove(option.menuOptionId())) {
                    count++;
                    valid &= !option.soldOut();
                    selected.add(new SelectedOption(group.optionGroupName(), option.optionName(),
                            option.extraAmount()));
                }
            }
            valid &= count <= group.maxSelectCount() && (count > 0 || !group.required());
        }
        // 남은 ID는 이 메뉴에 없는 선택지다
        valid &= remaining.isEmpty();
        String reason = menu.soldOut() ? MENU_SOLD_OUT : valid ? null : OPTION_CHANGED;
        return new Line(item, menu, selected, reason);
    }
}
