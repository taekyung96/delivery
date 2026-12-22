"use client";

import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { useToast } from "@/components/common/Toast";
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
    const { showToast } = useToast();

    async function handleDelete() {
        if (!menu) {
            return;
        }
        await deleteMenu(menu.menuId);
        onDeleted(menu.menuId);
        showToast({ variant: "success", message: "메뉴를 삭제했어요" });
    }

    return (
        <ConfirmDialog
            open={open}
            onClose={onClose}
            title={
                menu
                    ? `${menu.menuName}${objectParticle(menu.menuName)} 삭제할까요?`
                    : "삭제할까요?"
            }
            confirmLabel="삭제하기"
            onConfirm={handleDelete}
            errorMessage="삭제하지 못했어요"
        >
            <p className="text-body-sm text-text-secondary">
                삭제하면 손님 화면에서 바로 사라져요. 이미 들어온 주문 내역은
                그대로 남아요. 잠시 팔지 않을 거라면 판매 스위치를 꺼 주세요.
            </p>
        </ConfirmDialog>
    );
}
