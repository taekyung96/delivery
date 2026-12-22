/** 종 아이콘 선. 꺼짐은 사선이 있는 모양. */
const BELL_ON =
    "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0";
const BELL_OFF =
    "M8.7 3A6 6 0 0 1 18 8c0 2.7.4 4.6 1 6M17 17H3s3-2 3-9c0-.6.1-1.2.3-1.7M10.3 21a1.94 1.94 0 0 0 3.4 0M3 3l18 18";

/** 종 아이콘. 알림음 표시와 꺼짐 안내 띠가 함께 쓴다. */
export function BellIcon({
    off,
    className,
}: {
    off: boolean;
    className: string;
}) {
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
            <path d={off ? BELL_OFF : BELL_ON} />
        </svg>
    );
}

interface SoundToggleProps {
    enabled: boolean;
    onToggle: () => void;
}

/** 알림음 상태 표시 겸 켜고 끄기 버튼(누르는 영역 44px). */
export function SoundToggle({ enabled, onToggle }: SoundToggleProps) {
    return (
        <button
            type="button"
            aria-pressed={enabled}
            onClick={onToggle}
            className="flex h-11 shrink-0 items-center rounded-full focus-visible:outline-2 focus-visible:outline-primary"
        >
            <span
                className={`flex h-8 items-center gap-1.5 rounded-full px-3 text-caption font-bold md:h-9 ${
                    enabled
                        ? "bg-bg-muted text-text-button-secondary"
                        : "bg-warning-surface text-warning-text"
                }`}
            >
                <BellIcon off={!enabled} className="size-4" />
                알림음 {enabled ? "켜짐" : "꺼짐"}
            </span>
        </button>
    );
}
