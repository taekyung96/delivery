import { formatFileSize } from "@/lib/utils/formatFileSize";

const ROW_CLASS =
    "flex min-h-13 w-full items-center gap-3 rounded-md border border-border-default bg-white pr-1 pl-4 text-left";

function Icon({ path, className }: { path: string; className: string }) {
    return (
        <svg
            viewBox="0 0 24 24"
            aria-hidden="true"
            className={`size-5 shrink-0 ${className}`}
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
        >
            <path d={path} />
        </svg>
    );
}

interface FileRowProps {
    name: string;
    size: number;
    /** 있으면 오른쪽에 빼기 버튼을 둔다. */
    onRemove?: () => void;
    /** 있으면 줄 전체가 내려받기 버튼이다. */
    onDownload?: () => void;
    disabled?: boolean;
}

/** 첨부파일 한 줄. 편집(빼기)과 보기(내려받기)가 같이 쓴다. */
export function FileRow({
    name,
    size,
    onRemove,
    onDownload,
    disabled = false,
}: FileRowProps) {
    const content = (
        <>
            <Icon
                path="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8zM14 3v5h5"
                className="text-text-tertiary"
            />
            <span className="min-w-0 flex-1 truncate text-label font-medium text-text-primary">
                {name}
            </span>
            <span className="text-caption whitespace-nowrap text-text-tertiary tabular-nums">
                {formatFileSize(size)}
            </span>
        </>
    );
    if (onRemove) {
        return (
            <div className={ROW_CLASS}>
                {content}
                <button
                    type="button"
                    aria-label={`${name} 빼기`}
                    disabled={disabled}
                    onClick={onRemove}
                    className="flex size-11 shrink-0 items-center justify-center disabled:opacity-50"
                >
                    <Icon
                        path="M6 6l12 12M18 6L6 18"
                        className="text-text-tertiary"
                    />
                </button>
            </div>
        );
    }
    return (
        <button
            type="button"
            aria-label={`${name} 내려받기, ${formatFileSize(size)}`}
            disabled={disabled}
            onClick={onDownload}
            className={`${ROW_CLASS} disabled:opacity-50`}
        >
            {content}
            <span className="flex size-11 shrink-0 items-center justify-center">
                <Icon
                    path="M12 4v11M7 11l5 5 5-5M5 20h14"
                    className="text-primary"
                />
            </span>
        </button>
    );
}
