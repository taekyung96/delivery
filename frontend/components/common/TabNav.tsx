import Link from "next/link";

/** 화면 안의 탭 줄. 탭마다 주소가 있다. */
export function TabNav({
    label,
    tabs,
}: {
    label: string;
    tabs: { label: string; href: string; active: boolean }[];
}) {
    return (
        <nav
            aria-label={label}
            className="flex shrink-0 border-b border-border-default md:mx-6 md:mb-4 md:gap-5"
        >
            {tabs.map((tab) => (
                <Link
                    key={tab.href}
                    href={tab.href}
                    aria-current={tab.active ? "page" : undefined}
                    className={`flex h-11 flex-1 items-center justify-center border-b-2 px-1 text-body-sm md:flex-none ${tab.active ? "border-text-primary font-bold text-text-primary" : "border-transparent font-medium text-text-tertiary"}`}
                >
                    {tab.label}
                </Link>
            ))}
        </nav>
    );
}
