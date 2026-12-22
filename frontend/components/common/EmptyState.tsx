/** 보여줄 내용이 없는 영역의 안내 카드: 그래프 아이콘, 제목, 설명. */
export function EmptyState({
    title,
    description,
    className = "",
}: {
    title: string;
    description: string;
    className?: string;
}) {
    return (
        <div
            className={`flex flex-col items-center justify-center gap-3 rounded-xl border border-border-default px-5 py-10 text-center ${className}`}
        >
            <span className="flex size-14 items-center justify-center rounded-full bg-bg-muted text-text-tertiary">
                <svg
                    viewBox="0 0 24 24"
                    aria-hidden="true"
                    className="size-6"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                >
                    <path d="M4 20h16M7 16v-5M12 16V6M17 16v-8" />
                </svg>
            </span>
            <p className="text-subheading font-bold text-text-primary">
                {title}
            </p>
            <p className="max-w-60 text-label text-text-secondary md:max-w-none">
                {description}
            </p>
        </div>
    );
}
