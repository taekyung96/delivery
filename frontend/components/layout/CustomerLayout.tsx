"use client";

import Link from "next/link";
import type { ReactNode } from "react";
import { Logo } from "@/components/common/Logo";
import { useCart } from "@/hooks/useCart";
import { SERVICE_NAME } from "@/lib/constants/service";

const NAV_CLASS =
    "flex min-h-11 items-center gap-2 rounded-md px-3 text-body-sm font-medium text-text-button-secondary hover:bg-bg-muted";

/** 손님 화면 틀. PC(1024px~)는 위쪽 메뉴와 아래 안내가 붙고, 그보다 좁으면 화면마다 머리 줄을 그린다. */
export function CustomerLayout({ children }: { children: ReactNode }) {
    const { count } = useCart();
    return (
        <div className="flex min-h-dvh flex-col tabular-nums">
            <header className="hidden border-b border-border-default lg:block">
                <div className="mx-auto flex w-full max-w-300 items-center justify-between px-6 py-3">
                    <Link href="/" aria-label={`${SERVICE_NAME} 홈`}>
                        <Logo size="title" />
                    </Link>
                    <nav aria-label="주요 메뉴" className="flex gap-1">
                        <Link href="/orders" className={NAV_CLASS}>
                            주문내역
                        </Link>
                        <Link href="/cart" className={NAV_CLASS}>
                            장바구니
                            {count > 0 && (
                                <span className="flex h-5 min-w-5 items-center justify-center rounded-full bg-primary px-1 text-micro font-bold text-text-on-primary">
                                    {count}
                                </span>
                            )}
                        </Link>
                        <Link href="/my" className={NAV_CLASS}>
                            내 정보
                        </Link>
                    </nav>
                </div>
            </header>
            {children}
            <footer className="hidden border-t border-border-default bg-bg-subtle lg:block">
                <div className="mx-auto flex w-full max-w-300 justify-between px-6 py-8 text-caption text-text-tertiary">
                    <span>{SERVICE_NAME}</span>
                    <span className="flex gap-4 underline">
                        <span>이용약관</span>
                        <span>개인정보 처리방침</span>
                    </span>
                </div>
            </footer>
        </div>
    );
}
