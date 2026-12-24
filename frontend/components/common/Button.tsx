import type { ButtonHTMLAttributes } from "react";
import { Spinner } from "@/components/common/Spinner";

export type ButtonVariant =
    | "primary"
    | "secondary"
    | "danger"
    | "outline"
    | "dangerOutline"
    | "warning";
export type ButtonSize = "large" | "medium";

/** 변형별 색. primary는 한 화면에 하나만 쓴다. */
const VARIANT_CLASS: Record<ButtonVariant, string> = {
    primary: "bg-primary text-text-on-primary",
    secondary: "bg-bg-muted text-text-button-secondary",
    danger: "bg-danger text-text-on-primary",
    outline: "border border-border-strong bg-white text-text-primary",
    // 위험한 동작(계정 정지 등)이지만 확인 전이라 solid danger보다 약하게 보여준다
    dangerOutline: "border border-danger-text/40 bg-white text-danger-text",
    // 경고 안내 띠 안의 동작(알림음 켜기 등)
    warning: "bg-warning-text text-text-on-primary",
};

/** large 56px(화면 아래 주요 버튼), medium 48px(사장님·운영자 PC 화면은 40px). */
const SIZE_CLASS: Record<ButtonSize, string> = {
    large: "h-14 rounded-lg text-subheading",
    medium: "h-12 rounded-md text-body-sm compact:h-10 compact:px-4 compact:text-label",
};

/** 스피너 크기 — large 버튼은 md, medium 버튼은 sm (ADR 0021). */
const SPINNER_SIZE: Record<ButtonSize, "sm" | "md"> = {
    large: "md",
    medium: "sm",
};

/** 버튼 모양 클래스. 화면을 옮기는 링크를 버튼처럼 그릴 때 쓴다. */
export function buttonClass(
    variant: ButtonVariant = "primary",
    size: ButtonSize = "large",
): string {
    return `inline-flex items-center justify-center gap-2 px-5 font-bold focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:border-transparent disabled:bg-border-default disabled:text-text-placeholder ${VARIANT_CLASS[variant]} ${SIZE_CLASS[size]}`;
}

/** 주 버튼(medium) 모양의 링크. 화면을 옮기는 "만들기"류에 쓴다. */
export const LINK_BUTTON_CLASS = buttonClass("primary", "medium");

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
    variant?: ButtonVariant;
    size?: ButtonSize;
    /** 처리 중이면 글자 앞에 스피너를 보여주고 disabled·aria-busy를 함께 건다 (ADR 0021). */
    loading?: boolean;
}

/**
 * 화면의 동작 하나를 실행하는 버튼. 처리 중(loading)에는 disabled + aria-busy로 잠그고
 * 글자 앞에 스피너를 보여준다(중복 요청 방지, `useAsyncAction`과 함께 쓴다).
 */
export function Button({
    variant = "primary",
    size = "large",
    type = "button",
    className = "",
    loading = false,
    disabled,
    children,
    ...props
}: ButtonProps) {
    return (
        <button
            type={type}
            disabled={disabled || loading}
            aria-busy={loading || undefined}
            className={`${buttonClass(variant, size)} ${className}`}
            {...props}
        >
            {loading && <Spinner size={SPINNER_SIZE[size]} />}
            {children}
        </button>
    );
}
