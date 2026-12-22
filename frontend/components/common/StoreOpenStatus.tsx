/** 글자·점 크기. inherit는 부모의 글자 크기를 따른다. */
const SIZE_CLASS = {
    inherit: { text: "gap-1.5", dot: "size-2" },
    md: { text: "gap-1.5 text-label", dot: "size-2" },
    lg: { text: "gap-2 text-heading", dot: "size-2.5" },
};

interface StoreOpenStatusProps {
    open: boolean;
    size?: keyof typeof SIZE_CLASS;
}

/** 가게 영업 상태 표시 (점 + 글자). 영업 중은 대표 색, 준비 중은 회색이다. */
export function StoreOpenStatus({
    open,
    size = "inherit",
}: StoreOpenStatusProps) {
    return (
        <span
            className={`inline-flex items-center font-bold ${SIZE_CLASS[size].text} ${open ? "text-primary" : "text-text-secondary"}`}
        >
            <span
                aria-hidden="true"
                className={`rounded-full ${SIZE_CLASS[size].dot} ${open ? "bg-primary" : "bg-text-tertiary"}`}
            />
            {open ? "영업 중" : "준비 중"}
        </span>
    );
}
