"use client";

import type { ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { messageOf } from "@/lib/api/client";

interface ConfirmDialogProps {
    open: boolean;
    onClose: () => void;
    title: string;
    children: ReactNode;
    confirmLabel: string;
    /** 되돌릴 수 없는 삭제는 danger. */
    variant?: "primary" | "danger";
    /** 확인을 눌렀을 때의 요청. 실패하면 창을 연 채 errorMessage(또는 서버 문구)를 알린다. */
    onConfirm: () => Promise<void>;
    errorMessage: string;
}

/** "취소 / 실행" 확인 창. 삭제·보내기처럼 한 번 더 물어야 하는 동작에 쓴다. */
export function ConfirmDialog({
    open,
    onClose,
    title,
    children,
    confirmLabel,
    variant = "danger",
    onConfirm,
    errorMessage,
}: ConfirmDialogProps) {
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();

    async function handleConfirm() {
        try {
            await run(onConfirm);
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, errorMessage),
            });
        }
    }

    return (
        <Dialog
            open={open}
            onClose={onClose}
            closeDisabled={pending}
            title={title}
        >
            {children}
            <div className="mt-1 flex gap-2 md:justify-end">
                <Button
                    variant="secondary"
                    size="medium"
                    className="flex-1 md:flex-initial"
                    onClick={onClose}
                    disabled={pending}
                >
                    취소
                </Button>
                <Button
                    variant={variant}
                    size="medium"
                    className="flex-1 md:flex-initial"
                    onClick={handleConfirm}
                    loading={pending}
                >
                    {confirmLabel}
                </Button>
            </div>
        </Dialog>
    );
}
