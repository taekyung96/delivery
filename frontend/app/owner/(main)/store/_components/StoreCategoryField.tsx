import { Chip } from "@/components/common/Chip";
import type { CodeItem } from "@/types/code";

/** 서버 검증과 같은 최대 개수 (ADR 0024). */
const MAX_CATEGORIES = 3;

interface StoreCategoryFieldProps {
    codes: CodeItem[];
    loading: boolean;
    /** 고른 분류 코드. */
    value: string[];
    onChange: (value: string[]) => void;
    error?: string;
}

/** 가게 분류 선택 칩. 최대 개수를 고르면 나머지는 잠근다. 사용 안 함 분류는 고른 상태일 때만 보인다. */
export function StoreCategoryField({
    codes,
    loading,
    value,
    onChange,
    error,
}: StoreCategoryFieldProps) {
    return (
        <div
            role="group"
            aria-labelledby="store-category-label"
            aria-describedby="store-category-help"
            className="flex flex-col gap-2"
        >
            <div className="flex justify-between text-label font-medium text-text-secondary">
                <span id="store-category-label">
                    가게 분류 (최대 {MAX_CATEGORIES}개)
                </span>
                <span className="tabular-nums">
                    {value.length} / {MAX_CATEGORIES}
                </span>
            </div>
            {codes.length === 0 ? (
                <p className="text-caption text-text-tertiary">
                    {loading
                        ? "분류를 불러오는 중이에요"
                        : "분류를 불러오지 못했어요. 새로 고침해 주세요"}
                </p>
            ) : (
                <div className="flex flex-wrap gap-2">
                    {codes.map(({ code, codeName, use }) => {
                        const selected = value.includes(code);
                        if (!use && !selected) {
                            return null;
                        }
                        return (
                            <Chip
                                key={code}
                                role="checkbox"
                                selected={selected}
                                disabled={
                                    !selected && value.length >= MAX_CATEGORIES
                                }
                                onSelect={() =>
                                    onChange(
                                        selected
                                            ? value.filter((c) => c !== code)
                                            : [...value, code],
                                    )
                                }
                            >
                                {codeName}
                            </Chip>
                        );
                    })}
                </div>
            )}
            <p
                id="store-category-help"
                role={error ? "alert" : undefined}
                className={`break-keep text-caption ${error ? "text-danger-text" : "text-text-tertiary"}`}
            >
                {error ?? "고른 분류 모두에서 손님이 가게를 찾을 수 있어요"}
            </p>
        </div>
    );
}
