/** 인원수 요약 칸. danger 칸은 값이 있을 때 빨간 글씨. */
export function StatCards({
    items,
}: {
    items: { label: string; count: number; danger?: boolean }[];
}) {
    return (
        <dl className="grid grid-cols-3 gap-2 md:gap-3">
            {items.map((item) => (
                <div
                    key={item.label}
                    className="rounded-xl border border-border-default p-3 md:px-5 md:py-4"
                >
                    <dt className="text-label text-text-tertiary">
                        {item.label}
                    </dt>
                    <dd
                        className={`text-title-2 font-bold tabular-nums ${item.danger && item.count > 0 ? "text-danger-text" : ""}`}
                    >
                        {item.count.toLocaleString("ko-KR")}명
                    </dd>
                </div>
            ))}
        </dl>
    );
}
