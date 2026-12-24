"use client";

import Link from "next/link";
import { CartIcon } from "@/components/layout/CustomerIcons";
import { useCart } from "@/hooks/useCart";

/** 장바구니에 담은 개수. 0개면 그리지 않는다. */
export function CartCount({
    count,
    className = "",
}: {
    count: number;
    className?: string;
}) {
    return (
        count > 0 && (
            <span
                className={`flex h-5 min-w-5 items-center justify-center rounded-full bg-primary px-1 text-micro font-bold text-text-on-primary ${className}`}
            >
                {count}
            </span>
        )
    );
}

/** 모바일 머리 줄의 장바구니 아이콘. */
export function CartLink() {
    const { count } = useCart();
    return (
        <Link
            href="/cart"
            aria-label={count > 0 ? `장바구니, ${count}개` : "장바구니"}
            className="relative flex size-11 items-center justify-center"
        >
            <CartIcon />
            <CartCount count={count} className="absolute top-0.5 right-0" />
        </Link>
    );
}
