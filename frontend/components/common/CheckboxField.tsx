import type { InputHTMLAttributes, ReactNode } from "react";

/** 글자가 옆에 붙은 체크박스 한 줄. */
export function CheckboxField({
    children,
    ...props
}: Omit<InputHTMLAttributes<HTMLInputElement>, "type" | "className"> & {
    children: ReactNode;
}) {
    return (
        <label className="flex min-h-11 items-center gap-2.5 text-body-sm font-medium text-text-primary">
            <input
                type="checkbox"
                className="size-6 shrink-0 accent-primary"
                {...props}
            />
            {children}
        </label>
    );
}
