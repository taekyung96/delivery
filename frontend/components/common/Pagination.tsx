import { Button } from "@/components/common/Button";

/** 이전·다음 페이지 이동. page는 0부터이고, 한 페이지뿐이면 그리지 않는다. */
export function Pagination({
    page,
    totalPages,
    onChange,
}: {
    page: number;
    totalPages: number;
    onChange: (page: number) => void;
}) {
    if (totalPages <= 1) {
        return null;
    }
    return (
        <div className="flex items-center justify-center gap-3 pt-2">
            <Button
                variant="outline"
                size="medium"
                disabled={page === 0}
                onClick={() => onChange(page - 1)}
            >
                이전
            </Button>
            <span className="text-caption text-text-tertiary tabular-nums">
                {page + 1} / {totalPages}
            </span>
            <Button
                variant="outline"
                size="medium"
                disabled={page >= totalPages - 1}
                onClick={() => onChange(page + 1)}
            >
                다음
            </Button>
        </div>
    );
}
