"use client";

import { Dialog } from "@/components/common/Dialog";
import { SocialLoginButtons } from "@/components/layout/SocialLoginButtons";

/** 주문하기를 누른 비로그인 손님에게 띄우는 간편 로그인 창. */
export function LoginSheet({
    open,
    onClose,
}: {
    open: boolean;
    onClose: () => void;
}) {
    return (
        <Dialog
            open={open}
            onClose={onClose}
            title="로그인하고 주문을 이어가세요"
        >
            <p className="-mt-3 text-body-sm text-text-secondary">
                담은 메뉴는 그대로 남아 있어요
            </p>
            <SocialLoginButtons className="" />
        </Dialog>
    );
}
