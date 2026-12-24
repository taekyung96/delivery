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
export const NextIcon = () => <Icon className="size-5" d="M9 5l7 7-7 7" />;
export const UserIcon = () => (
    <Icon
        className="size-6"
        d="M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM4 20c1.5-4 4.5-6 8-6s6.5 2 8 6"
    />
);
export const StarOutlineIcon = () => (
    <Icon
        className="size-6"
        d="M12 4l2.5 5 5.5.8-4 3.9.9 5.5-4.9-2.6-4.9 2.6.9-5.5-4-3.9 5.5-.8z"
    />
);
export const PinIcon = () => (
    <Icon
        className="size-6"
        d="M12 21s-7-6-7-11a7 7 0 0 1 14 0c0 5-7 11-7 11zM12 7.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z"
    />
);
export const DocumentIcon = () => (
    <Icon className="size-6" d="M6 3h9l4 4v14H6zM9 12h6M9 16h6" />
);
export const LockIcon = () => (
    <Icon
        className="size-6"
        d="M7 11h10a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2zM8 11V8a4 4 0 0 1 8 0v3"
    />
);
export const HomeIcon = () => (
    <Icon className="size-6" d="M4 10.5L12 4l8 6.5V20H4z" />
);
export const ReceiptIcon = () => (
    <Icon className="size-6" d="M6 3h12v18l-3-2-3 2-3-2-3 2zM9 8h6M9 12h6" />
);
