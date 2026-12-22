import { formatPrice } from "@/lib/utils/formatPrice";
import type { SalesMenu } from "@/types/sales";

/** 많이 팔린 메뉴 순위. 막대 길이는 1위 금액 대비다. */
export function MenuRanking({ menus }: { menus: SalesMenu[] }) {
    if (menus.length === 0) {
        return (
            <p className="text-label text-text-secondary">
                아직 판매한 메뉴가 없어요
            </p>
        );
    }
    return (
        <ol className="flex flex-col gap-3">
            {menus.map((menu, index) => (
                <li key={menu.menuId} className="flex flex-col gap-1">
                    <span className="flex justify-between gap-2 text-label">
                        <span className="min-w-0 break-all">
                            <strong className="mr-1">{index + 1}</strong>
                            {menu.menuName}{" "}
                            <span className="text-text-tertiary">
                                {menu.quantity.toLocaleString("ko-KR")}개
                            </span>
                        </span>
                        <strong className="shrink-0 tabular-nums">
                            {formatPrice(menu.amount)}
                        </strong>
                    </span>
                    <span
                        aria-hidden="true"
                        className="h-2 rounded-r-sm bg-primary"
                        style={{ width: `${menu.ratio}%` }}
                    />
                </li>
            ))}
        </ol>
    );
}
