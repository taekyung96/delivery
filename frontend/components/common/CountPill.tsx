/** 건수 알약. 주문 보드의 탭·칸 제목과 사이드바의 새 주문 수에 쓴다. */
export function CountPill({
    count,
    highlight,
    onPrimary = false,
}: {
    count: number;
    highlight: boolean;
    /** 파란 바탕 위에 놓일 때 흰 알약으로 뒤집는다. */
    onPrimary?: boolean;
}) {
    return (
        <span
            className={`flex h-5 min-w-6 items-center justify-center rounded-full px-1.5 text-caption font-bold ${
                onPrimary
                    ? "bg-white text-primary"
                    : highlight && count > 0
                      ? "bg-primary text-text-on-primary"
                      : "bg-bg-muted text-text-button-secondary"
            }`}
        >
            {count}
        </span>
    );
}
