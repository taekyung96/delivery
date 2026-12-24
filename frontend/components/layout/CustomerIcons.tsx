/** 손님 화면에서 함께 쓰는 선 아이콘. */
function Icon({ d, className }: { d: string; className: string }) {
    return (
        <svg
            viewBox="0 0 24 24"
            aria-hidden="true"
            className={className}
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
        >
            <path d={d} />
        </svg>
    );
}

export const CartIcon = ({ className = "size-6" }) => (
    <Icon
        className={className}
        d="M3 4h2l2.2 11h11.3L21 7H6.2M9 18a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3zM17 18a1.5 1.5 0 1 0 0 3 1.5 1.5 0 0 0 0-3z"
    />
);
export const BackIcon = () => <Icon className="size-6" d="M15 5l-7 7 7 7" />;
export const HomeIcon = () => (
    <Icon className="size-6" d="M4 10.5L12 4l8 6.5V20H4z" />
);
export const ReceiptIcon = () => (
    <Icon className="size-6" d="M6 3h12v18l-3-2-3 2-3-2-3 2zM9 8h6M9 12h6" />
);
