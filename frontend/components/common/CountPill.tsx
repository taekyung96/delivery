/** 건수 알약. 주문 보드의 탭·칸 제목과 사이드바의 새 주문 수에 쓴다. */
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
