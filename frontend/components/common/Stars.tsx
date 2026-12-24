export const RATINGS = [1, 2, 3, 4, 5];

/** 별 1개. filled면 별점 색으로 채운다. */
export function StarIcon({
    filled,
    className = "size-4",
}: {
    filled: boolean;
    className?: string;
}) {
    return (
        <svg
            viewBox="0 0 24 24"
            aria-hidden="true"
            fill="currentColor"
            className={`${className} shrink-0 ${filled ? "text-rating" : "text-border-strong"}`}
        >
            <path d="M12 3l2.8 5.7 6.2.9-4.5 4.4 1.1 6.2L12 17.3l-5.6 2.9 1.1-6.2L3 9.6l6.2-.9z" />
        </svg>
    );
}

/** 별 5개로 보여 주는 별점. 소수는 반올림해 채운다. */
export function Stars({ rating }: { rating: number }) {
    return (
        <span
            role="img"
            aria-label={`별점 5점 만점에 ${rating}점`}
            className="inline-flex gap-1"
        >
            {RATINGS.map((value) => (
                <StarIcon key={value} filled={value <= Math.round(rating)} />
            ))}
        </span>
    );
}
