"use client";

import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { suspendOwner } from "@/lib/api/adminOwner";
import { ApiError } from "@/lib/api/client";

interface OwnerSuspendDialogProps {
    open: boolean;
    onClose: () => void;
    userId: number;
    userName: string;
    /** 정지 처리가 끝나면(성공) 알린다 — 상세 정보를 다시 불러오도록. */
    onSuspended: () => void;
}

function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
}

/**
 * 계정 정지 확인 대화상자 (A1). "정지하기"는 danger — 되돌리려면 상세 화면에서 정지 해제해야 한다.
 */
export function OwnerSuspendDialog({
    open,
    onClose,
    userId,
    userName,
    onSuspended,
}: OwnerSuspendDialogProps) {
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();

    async function handleSuspend() {
        try {
            const ok = await run(async () => {
                await suspendOwner(userId);
                return true;
            });
            if (!ok) {
                return;
            }
            onSuspended();
            showToast({
                variant: "success",
                message: `${userName} 사장님 계정을 정지했어요`,
            });
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "정지하지 못했어요"),
            });
        }
    }

    return (
        <Dialog
            open={open}
            onClose={onClose}
            closeDisabled={pending}
            title={`${userName} 사장님 계정을 정지할까요?`}
        >
            <p className="text-body-sm text-text-secondary">
                정지하면 바로 로그아웃되고 다시 로그인할 수 없어요. 가게는 손님
                화면에 그대로 보이니, 필요하면 영업 상태도 확인해 주세요. 언제든
                정지를 해제할 수 있어요.
            </p>
            <div className="mt-1 flex gap-2">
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
                    variant="danger"
                    size="medium"
                    className="flex-1 md:flex-initial"
                    onClick={handleSuspend}
                    loading={pending}
                >
                    정지하기
                </Button>
            </div>
        </Dialog>
    );
}
