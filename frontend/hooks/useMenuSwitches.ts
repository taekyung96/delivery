"use client";

import { useOptimistic } from "react";
import { useOptimisticToggle } from "@/hooks/useOptimisticToggle";
import {
    changeMenuOptionSoldOut,
    changeMenuSignature,
    changeMenuSoldOut,
} from "@/lib/api/menu";
import type { MenuItem } from "@/types/menu";

/** 저장 버튼 없이 바로 바뀌는 메뉴 값. */
type MenuValues = Partial<
    Pick<MenuItem, "soldOut" | "signature" | "imageUrl" | "optionGroups">
>;
/** 바꿀 값. 옵션처럼 지금 값에서 일부만 바꾸는 경우는 함수로 만든다. */
type MenuPatch = MenuValues | ((menu: MenuItem) => MenuValues);

/** 선택지 하나의 품절 값만 바꾼다. */
const optionSoldOut =
    (menuOptionId: number, soldOut: boolean) =>
    (menu: MenuItem): MenuValues => ({
        optionGroups: menu.optionGroups.map((group) => ({
            ...group,
            options: group.options.map((option) =>
                option.menuOptionId === menuOptionId
                    ? { ...option, soldOut }
                    : option,
            ),
        })),
    });

/**
 * 메뉴 판매·대표·옵션 품절 스위치(옵티미스틱)와 사진 교체 결과를 목록에 반영한다.
 * 늦게 온 응답이 다른 값을 덮지 않게 요청으로 바꾼 값만 반영한다.
 */
export function useMenuSwitches(
    menus: MenuItem[],
    setMenus: (update: (prev: MenuItem[]) => MenuItem[]) => void,
) {
    const merge = (list: MenuItem[], menuId: number, patch: MenuPatch) =>
        list.map((m) =>
            m.menuId === menuId
                ? { ...m, ...(typeof patch === "function" ? patch(m) : patch) }
                : m,
        );
    // 누르는 즉시 바뀐 값을 보여준다. 실패하면 menus가 그대로라 자동으로 되돌아간다 (F5)
    const [optimisticMenus, applyOptimistic] = useOptimistic(
        menus,
        (state, change: { menuId: number; patch: MenuPatch }) =>
            merge(state, change.menuId, change.patch),
    );
    const toggle = useOptimisticToggle();

    function change(
        key: string,
        menuId: number,
        patch: MenuPatch,
        request: () => Promise<MenuPatch>,
        failMessage: string,
    ) {
        toggle(
            `${key}-${menuId}`,
            () => applyOptimistic({ menuId, patch }),
            async () => {
                const result = await request();
                setMenus((prev) => merge(prev, menuId, result));
            },
            failMessage,
        );
    }

    return {
        menus: optimisticMenus,
        changeSoldOut({ menuId }: MenuItem, soldOut: boolean) {
            change(
                "soldOut",
                menuId,
                { soldOut },
                async () => ({
                    soldOut: (await changeMenuSoldOut(menuId, soldOut)).soldOut,
                }),
                "품절 상태를 바꾸지 못했어요",
            );
        },
        changeSignature({ menuId }: MenuItem, signature: boolean) {
            change(
                "signature",
                menuId,
                { signature },
                async () => ({
                    signature: (await changeMenuSignature(menuId, signature))
                        .signature,
                }),
                "대표 메뉴를 바꾸지 못했어요",
            );
        },
        changeOptionSoldOut(
            { menuId }: MenuItem,
            menuOptionId: number,
            soldOut: boolean,
        ) {
            change(
                `option-${menuOptionId}`,
                menuId,
                optionSoldOut(menuOptionId, soldOut),
                async () =>
                    optionSoldOut(
                        menuOptionId,
                        (await changeMenuOptionSoldOut(menuOptionId, soldOut))
                            .soldOut,
                    ),
                "품절 상태를 바꾸지 못했어요",
            );
        },
        changeImage({ menuId, imageUrl }: MenuItem) {
            setMenus((prev) => merge(prev, menuId, { imageUrl }));
        },
    };
}
