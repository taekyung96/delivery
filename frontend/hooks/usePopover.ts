import {
    useEffect,
    type FocusEvent,
    type KeyboardEvent,
    type RefObject,
} from "react";

/** 메뉴 위에 뜬 확인 창 안인지. 메뉴를 담은 모바일 서랍은 해당하지 않는다. */
function isInDialogAbove(target: EventTarget, root: HTMLElement): boolean {
    const dialog = (target as Element).closest?.('[aria-modal="true"]');
    return Boolean(dialog) && !dialog?.contains(root);
}

/**
 * 버튼 옆에 뜨는 창의 닫기 처리. 바깥을 누르거나 Esc를 누르거나 포커스가 밖으로 나가면 닫는다.
 * 위에 뜬 확인 창(저장하지 않고 나가기)에서는 닫지 않는다. 돌려준 처리기는 rootRef 요소에 붙인다.
 * @param rootRef 여는 버튼과 창을 함께 감싼 요소
 * @param triggerRef 여는 버튼. Esc로 닫으면 포커스가 돌아간다
 */
export function usePopover({
    open,
    onClose,
    rootRef,
    triggerRef,
}: {
    open: boolean;
    onClose: () => void;
    rootRef: RefObject<HTMLElement | null>;
    triggerRef: RefObject<HTMLElement | null>;
}) {
    useEffect(() => {
        if (!open) {
            return;
        }
        function handlePointerDown(event: PointerEvent) {
            const root = rootRef.current;
            if (
                root &&
                !root.contains(event.target as Node) &&
                !isInDialogAbove(event.target as Element, root)
            ) {
                onClose();
            }
        }
        document.addEventListener("pointerdown", handlePointerDown);
        return () =>
            document.removeEventListener("pointerdown", handlePointerDown);
    }, [open, onClose, rootRef]);

    return {
        onKeyDown(event: KeyboardEvent) {
            if (event.key === "Escape" && open) {
                // 모바일 서랍도 document에서 Esc를 듣는다 — 창만 닫히고 서랍은 남도록 여기서 멈춘다
                event.nativeEvent.stopImmediatePropagation();
                onClose();
                triggerRef.current?.focus();
            }
        },
        onBlur(event: FocusEvent<HTMLElement>) {
            if (
                open &&
                event.relatedTarget &&
                !event.currentTarget.contains(event.relatedTarget) &&
                !isInDialogAbove(event.relatedTarget, event.currentTarget)
            ) {
                onClose();
            }
        },
    };
}
