"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { Logo } from "@/components/common/Logo";
import { LogoutButton } from "@/components/layout/LogoutButton";
import { useRoleGuard } from "@/hooks/useRoleGuard";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { OWNER_MENU, type OwnerMenuIcon } from "@/lib/constants/ownerMenu";

/** 메뉴 아이콘 키 → 시안의 선 아이콘 경로(d). 선이 여러 개면 path를 여러 개 그린다. */
const MENU_ICON_PATHS: Record<OwnerMenuIcon, string[]> = {
    receipt: ["M6 3h12v18l-3-2-3 2-3-2-3 2z", "M9 8h6M9 12h6"],
    store: ["M4 10l1.5-5h13L20 10", "M5 10v10h14V10", "M4 10h16"],
    list: ["M4 6h16M4 12h16M4 18h10"],
};

/** 메뉴 항목이 현재 화면인지 판단한다. "/owner"는 정확히 일치할 때만, 나머지는 하위 경로도 포함한다. */
function isActiveMenu(href: string, pathname: string): boolean {
    if (href === "/owner") {
        return pathname === "/owner";
    }
    return pathname.startsWith(href);
}

/**
 * 사장님 화면 공통 레이아웃. 왼쪽 사이드바(로고·메뉴·로그아웃) + 오른쪽 본문.
 * 로그인한 사장님만 볼 수 있다. 로그인 화면(/owner/login)은 이 레이아웃 밖에 있다.
 * 태블릿(768px) 미만에서는 사이드바가 위쪽 가로 메뉴로 바뀐다.
 */
export function OwnerLayout({ children }: { children: ReactNode }) {
    const { member } = useRoleGuard("OWNER", LOGIN_PATH.OWNER);
    const pathname = usePathname();

    if (!member) {
        return (
            <p role="status" className="p-6 text-body-sm text-text-secondary">
                로그인 상태를 확인하고 있어요
            </p>
        );
    }

    return (
        <div className="flex min-h-screen flex-1 flex-col md:flex-row">
            {/* 폭: 태블릿 200px(시안), PC는 화면이 넓어 240px(1024~)·280px(1280~)로 넓힌다 (docs/design/screens.md) */}
            <aside className="flex w-full shrink-0 flex-col gap-1 border-b border-border-default bg-bg-subtle px-3 py-5 md:w-50 md:border-r md:border-b-0 lg:w-60 xl:w-70">
                <div className="flex flex-col gap-1 px-3 pt-1 pb-5">
                    <Logo size="small" />
                    <p className="text-caption text-text-tertiary">
                        사장님 · {member.nickname}
                    </p>
                </div>
                <nav
                    aria-label="사장님 메뉴"
                    className="flex flex-row gap-1 overflow-x-auto md:flex-col md:overflow-visible"
                >
                    {OWNER_MENU.map((item) => {
                        const active = isActiveMenu(item.href, pathname);
                        return (
                            <Link
                                key={item.href}
                                href={item.href}
                                aria-current={active ? "page" : undefined}
                                className={`flex min-h-12 shrink-0 items-center gap-2 rounded-md px-3 text-body-sm lg:text-body ${
                                    active
                                        ? "bg-primary-subtle font-bold text-primary"
                                        : "font-medium text-text-secondary"
                                }`}
                            >
                                <svg
                                    viewBox="0 0 24 24"
                                    aria-hidden="true"
                                    className="size-5 shrink-0"
                                    fill="none"
                                    stroke="currentColor"
                                    strokeWidth="2"
                                    strokeLinecap="round"
                                >
                                    {MENU_ICON_PATHS[item.icon].map((d) => (
                                        <path key={d} d={d} />
                                    ))}
                                </svg>
                                {item.label}
                            </Link>
                        );
                    })}
                </nav>
                <div className="flex-1" />
                <LogoutButton variant="text" loginPath={LOGIN_PATH.OWNER} />
            </aside>
            <main className="flex min-w-0 flex-1 flex-col">{children}</main>
        </div>
    );
}
