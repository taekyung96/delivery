"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { ApiError } from "@/lib/api/client";
import { deleteMenu } from "@/lib/api/menu";
import { objectParticle } from "@/lib/utils/koreanParticle";
import type { MenuItem } from "@/types/menu";

interface DeleteMenuDialogProps {
    open: boolean;
    onClose: () => void;
    /** 삭제 대상. 선택된 메뉴가 없으면 null(이때는 대화상자를 열지 않는다). */
    menu: MenuItem | null;
    /** 삭제에 성공하면 알린다. */
    onDeleted: (menuId: number) => void;
}

function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
}

/**
 * 메뉴 삭제 확인 대화상자 (D5). 실제로는 숨김 처리라 이미 들어온 주문 내역은 그대로 남는다.
 * 태블릿·PC는 가운데 대화상자, 모바일은 바텀시트로 같은 Dialog 컴포넌트가 보여준다.
 */
export function DeleteMenuDialog({
    open,
    onClose,
    menu,
    onDeleted,
}: DeleteMenuDialogProps) {
    const { run, pending } = useAsyncAction();
    const [error, setError] = useState<string | null>(null);

    async function handleDelete() {
        if (!menu) {
            return;
        }
        setError(null);
        try {
            const ok = await run(async () => {
                await deleteMenu(menu.menuId);
                return true;
            });
            if (!ok) {
                return;
            }
            onDeleted(menu.menuId);
        } catch (err) {
            setError(messageOf(err, "삭제하지 못했어요"));
        }
    }

    return (
        <Dialog
            open={open}
            onClose={onClose}
            closeDisabled={pending}
            title={
                menu
                    ? `${menu.menuName}${objectParticle(menu.menuName)} 삭제할까요?`
                    : "삭제할까요?"
            }
        >
            <p className="text-body-sm text-text-secondary">
                삭제하면 손님 화면에서 바로 사라져요. 이미 들어온 주문 내역은
                그대로 남아요. 잠시 팔지 않을 거라면 품절 처리를 써 주세요.
            </p>
            {error && (
                <p role="alert" className="text-caption text-danger-text">
                    {error}
                </p>
            )}
            <div className="mt-1 flex gap-2">
                <Button
                    variant="secondary"
                    size="large"
                    className="flex-1 md:flex-initial"
                    onClick={onClose}
                    disabled={pending}
                >
                    취소
                </Button>
                <Button
                    variant="danger"
                    size="large"
                    className="flex-1 md:flex-initial"
                    onClick={handleDelete}
                    loading={pending}
                >
                    삭제하기
                </Button>
            </div>
        </Dialog>
    );
}
