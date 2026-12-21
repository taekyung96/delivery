import type { ButtonHTMLAttributes } from "react";

export type ButtonVariant = "primary" | "secondary" | "danger" | "outline";
export type ButtonSize = "large" | "medium";

/** 변형별 색. primary는 한 화면에 하나만 쓴다. */
const VARIANT_CLASS: Record<ButtonVariant, string> = {
    primary: "bg-primary text-text-on-primary",
    secondary: "bg-bg-muted text-text-button-secondary",
    danger: "bg-danger text-text-on-primary",
    outline: "border border-border-strong bg-white text-text-primary",
};

/** large 56px(화면 아래 주요 버튼), medium 48px(사장님 화면·카드 안). */
const SIZE_CLASS: Record<ButtonSize, string> = {
    large: "h-14 rounded-lg text-subheading",
    medium: "h-12 rounded-md text-body-sm",
};

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
    variant?: ButtonVariant;
    size?: ButtonSize;
}

/**
 * 화면의 동작 하나를 실행하는 버튼. 처리 중에는 disabled로 잠그고 글자를 바꾼다(중복 요청 방지).
 */
export function Button({
    variant = "primary",
    size = "large",
    type = "button",
    className = "",
    ...props
}: ButtonProps) {
    return (
        <button
            type={type}
            className={`inline-flex items-center justify-center px-5 font-bold focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:border-transparent disabled:bg-border-default disabled:text-text-placeholder ${VARIANT_CLASS[variant]} ${SIZE_CLASS[size]} ${className}`}
            {...props}
        />
    );
}
