/** 자물쇠 아이콘 (바꿀 수 없음·권한 없음). */
export function LockIcon({ size = 16 }: { size?: number }) {
    return (
        <svg
            viewBox="0 0 24 24"
            width={size}
            height={size}
            aria-hidden="true"
            className="inline shrink-0"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
        >
            <path d="M6 11h12v9H6zM9 11V8a3 3 0 0 1 6 0v3" />
        </svg>
    );
}
