import Link from "next/link";
import type { ReactNode } from "react";

const CARD_CLASS =
    "flex w-full flex-col gap-2 rounded-xl border border-border-default p-4 text-left text-text-primary";

/** 모바일 목록 카드 1장. href가 있으면 링크, onClick이 있으면 버튼이다. */
export function ListCard({
    href,
    onClick,
    children,
}: {
    href?: string;
    onClick?: () => void;
    children: ReactNode;
}) {
    if (href) {
        return (
            <Link href={href} className={CARD_CLASS}>
                {children}
            </Link>
        );
    }
    if (onClick) {
        return (
            <button type="button" onClick={onClick} className={CARD_CLASS}>
                {children}
            </button>
        );
    }
    return <div className={CARD_CLASS}>{children}</div>;
}
