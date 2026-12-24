import { useId, type TextareaHTMLAttributes } from "react";
import { FIELD_SHAPE_CLASS } from "@/components/common/TextField";

/** 입력창과 테두리·모서리·글자색을 공유하되, 높이는 고정 대신 내용에 맞게 늘어난다. */
const TEXTAREA_CLASS = `min-h-20 py-3 compact:py-2 ${FIELD_SHAPE_CLASS}`;

interface TextAreaFieldProps extends TextareaHTMLAttributes<HTMLTextAreaElement> {
    label: string;
    /** 라벨을 화면에 그리지 않고 이름으로만 쓴다. */
    hideLabel?: boolean;
    /** 입력값 오류 문구. 있으면 테두리를 danger로 바꾸고 aria로 연결한다. */
    error?: string;
}

/**
 * 라벨이 위에 붙은 여러 줄 입력창. TextField와 같은 모양(FIELD_SHAPE_CLASS)을 공유한다.
 * 메뉴 설명처럼 선택 입력이면서 짧은 글을 받을 때 쓴다.
 */
export function TextAreaField({
    label,
    hideLabel = false,
    error,
    id,
    rows = 2,
    className = "",
    ...props
}: TextAreaFieldProps) {
    const generatedId = useId();
    const inputId = id ?? generatedId;
    const errorId = `${inputId}-error`;

    return (
        <div className="flex flex-col gap-2">
            <label
                htmlFor={inputId}
                className={
                    hideLabel
                        ? "sr-only"
                        : "text-label font-medium text-text-secondary"
                }
            >
                {label}
            </label>
            <textarea
                id={inputId}
                rows={rows}
                aria-invalid={error ? true : undefined}
                aria-describedby={error ? errorId : undefined}
                className={`${TEXTAREA_CLASS} resize-none ${error ? "border-danger" : "border-border-default"} ${className}`}
                {...props}
            />
            {error && (
                <p
                    id={errorId}
                    role="alert"
                    className="text-caption text-danger-text"
                >
                    {error}
                </p>
            )}
        </div>
    );
}
