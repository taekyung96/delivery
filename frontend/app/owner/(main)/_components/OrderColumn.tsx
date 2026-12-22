import type { ReactNode } from "react";

export type OrderColumnKey = "new" | "cooking" | "done";

/** 칸별 제목·빈 상태 문구·아이콘. */
export const ORDER_COLUMNS: Record<
    OrderColumnKey,
    { title: string; emptyTitle: string; emptyText: string; icon: string }
> = {
    new: {
        title: "신규",
        emptyTitle: "새 주문이 없어요",
        emptyText: "주문이 들어오면 알림음과 함께\n여기에 나타나요",
        icon: "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0",
    },
    cooking: {
        title: "조리 중",
        emptyTitle: "조리 중인 주문이 없어요",
        emptyText: "주문을 수락하면\n여기로 옮겨져요",
        icon: "M4 10h16v6a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4zM2 12h2M20 12h2M9 3c0 1.5-1 1.5-1 3M13 3c0 1.5-1 1.5-1 3M17 3c0 1.5-1 1.5-1 3",
    },
    done: {
        title: "완료",
        emptyTitle: "오늘 끝난 주문이 없어요",
        emptyText: "조리 완료하거나 거절한 주문이\n여기에 모여요",
        icon: "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0M8 12.5l2.5 2.5L16 9.5",
    },
};

/** 건수 알약. 모바일 탭과 칸 제목이 함께 쓴다. */
export function CountPill({
    count,
    highlight,
}: {
    count: number;
    highlight: boolean;
}) {
    return (
        <span
            className={`flex h-5 min-w-6 items-center justify-center rounded-full px-1.5 text-caption font-bold ${
                highlight && count > 0
                    ? "bg-primary text-text-on-primary"
                    : "bg-bg-muted text-text-button-secondary"
            }`}
        >
            {count}
        </span>
    );
}

interface OrderColumnProps {
    columnKey: OrderColumnKey;
    count: number;
    /** 모바일에서 고른 탭인지. 태블릿·PC는 세 칸을 모두 보여준다. */
    active: boolean;
    children: ReactNode;
}

/** 보드의 한 칸. 비어 있으면 빈 상태를 보여준다. */
export function OrderColumn({
    columnKey,
    count,
    active,
    children,
}: OrderColumnProps) {
    const column = ORDER_COLUMNS[columnKey];
    return (
        <section
            id={`order-column-${columnKey}`}
            role="tabpanel"
            aria-label={`${column.title} 주문`}
            className={`min-w-0 flex-col gap-3 md:flex ${active ? "flex" : "hidden"}`}
        >
            <div className="hidden items-center gap-2 px-0.5 pt-1 pb-2 md:flex">
                <h2 className="text-body font-bold">{column.title}</h2>
                <CountPill count={count} highlight={columnKey === "new"} />
            </div>
            {count > 0 ? (
                children
            ) : (
                <div className="flex min-h-120 flex-1 flex-col items-center justify-center gap-2 rounded-xl bg-bg-subtle px-4 py-6 text-center">
                    <span className="mb-1 flex size-14 items-center justify-center rounded-full bg-bg-muted text-text-tertiary">
                        <svg
                            viewBox="0 0 24 24"
                            aria-hidden="true"
                            className="size-6"
                            fill="none"
                            stroke="currentColor"
                            strokeWidth="1.8"
                            strokeLinecap="round"
                            strokeLinejoin="round"
                        >
                            <path d={column.icon} />
                        </svg>
                    </span>
                    <strong className="text-body">{column.emptyTitle}</strong>
                    <span className="whitespace-pre-line text-label text-text-secondary">
                        {column.emptyText}
                    </span>
                </div>
            )}
        </section>
    );
}
