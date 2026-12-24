"use client";

import { useEffect, useRef, useState } from "react";
import { groupMenus } from "@/lib/utils/menuOrder";
import type { MenuBoard, MenuItem } from "@/types/menu";
import { MenuRow } from "./MenuRow";

/** 대표 메뉴를 맨 위에 모으고, 카테고리 탭으로 이동하는 메뉴판. */
export function MenuBoardView({
    board,
    stuck,
    onSelect,
}: {
    board: MenuBoard;
    /** 모바일에서 위에 고정 머리 줄이 떠 있는지 */
    stuck: boolean;
    onSelect: (menu: MenuItem) => void;
}) {
    const byId = new Map(board.menus.map((menu) => [menu.menuId, menu]));
    const signature = board.menus.filter((menu) => menu.signature);
    const sections = [
        ...(signature.length > 0
            ? [{ id: "menu-signature", name: "대표 메뉴", menus: signature }]
            : []),
        ...groupMenus(board.menus, board.categories)
            .filter((group) => group.ids.length > 0)
            .map((group) => ({
                id: `menu-${group.key ?? "rest"}`,
                name: group.name || "메뉴",
                menus: group.ids.map((id) => byId.get(id)!),
            })),
    ];
    const [active, setActive] = useState<string | null>(null);
    const rootRef = useRef<HTMLDivElement>(null);
    const ids = sections.map((section) => section.id).join();

    // 스크롤 위치에 맞는 탭을 켠다: 탭 줄 아래를 지난 마지막 구역
    useEffect(() => {
        function handleScroll() {
            const passed = [
                ...(rootRef.current?.querySelectorAll("section") ?? []),
            ].filter((el) => el.getBoundingClientRect().top <= 128);
            setActive(passed.at(-1)?.id ?? null);
        }
        window.addEventListener("scroll", handleScroll, { passive: true });
        return () => window.removeEventListener("scroll", handleScroll);
    }, [ids]);

    const current = active ?? sections[0]?.id;

    return (
        <div ref={rootRef} className="flex flex-col lg:gap-4">
            <nav
                aria-label="메뉴 분류"
                className={`sticky z-10 flex gap-1 overflow-x-auto border-b border-border-default bg-white px-3 scrollbar-none lg:top-0 lg:px-0 ${stuck ? "top-14" : "top-0"}`}
            >
                {sections.map((section) => (
                    <button
                        key={section.id}
                        type="button"
                        aria-current={section.id === current || undefined}
                        onClick={() =>
                            document
                                .getElementById(section.id)
                                ?.scrollIntoView()
                        }
                        className={`min-h-12 shrink-0 border-b-2 px-3 text-body-sm whitespace-nowrap ${section.id === current ? "border-text-primary font-bold" : "border-transparent font-medium text-text-secondary"}`}
                    >
                        {section.name}
                    </button>
                ))}
            </nav>
            <div className="flex flex-col px-6 pb-6 lg:gap-6 lg:px-0">
                {sections.map((section) => (
                    <section
                        key={section.id}
                        id={section.id}
                        className="flex scroll-mt-28 flex-col lg:scroll-mt-12 lg:gap-4"
                    >
                        <h2 className="pt-5 pb-1 text-heading font-bold lg:pt-2 lg:pb-0">
                            {section.name}
                        </h2>
                        <div className="flex flex-col lg:grid lg:gap-4 xl:grid-cols-2">
                            {section.menus.map((menu) => (
                                <MenuRow
                                    key={menu.menuId}
                                    menu={menu}
                                    showSignature={
                                        section.id !== "menu-signature"
                                    }
                                    onSelect={() => onSelect(menu)}
                                />
                            ))}
                        </div>
                    </section>
                ))}
            </div>
        </div>
    );
}
