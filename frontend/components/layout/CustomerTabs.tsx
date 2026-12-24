import Link from "next/link";
import { HomeIcon, ReceiptIcon } from "@/components/layout/CustomerIcons";

const TABS = [
    { key: "home", href: "/", label: "홈", Icon: HomeIcon },
    { key: "orders", href: "/orders", label: "주문내역", Icon: ReceiptIcon },
] as const;

/** 아래 탭 메뉴(1024px 미만). 첫 화면과 주문 내역에만 둔다. */
export function CustomerTabs({ active }: { active: "home" | "orders" }) {
    return (
        <nav
            aria-label="하단 메뉴"
            className="sticky bottom-0 z-10 mt-auto grid h-16 shrink-0 grid-cols-2 border-t border-border-default bg-white lg:hidden"
        >
            {TABS.map(({ key, href, label, Icon }) => (
                <Link
                    key={key}
                    href={href}
                    aria-current={key === active ? "page" : undefined}
                    className={`flex flex-col items-center justify-center gap-1 text-micro ${key === active ? "font-bold text-text-primary" : "font-medium text-text-placeholder"}`}
                >
                    <Icon />
                    {label}
                </Link>
            ))}
        </nav>
    );
}
