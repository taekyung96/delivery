import type { MenuOptionGroupDraft, MenuOptionGroupInput } from "@/types/menu";

/** 서버 검증과 같은 범위 (ADR 0030). */
export const OPTION_GROUP_MAX = 10;
export const OPTION_MAX = 30;
export const OPTION_NAME_MAX = 30;
export const OPTION_AMOUNT_MAX = 1_000_000;

let lastTempId = 0;

/** 아직 저장하지 않은 그룹·선택지에 붙이는 음수 ID. */
export function tempOptionId(): number {
    lastTempId -= 1;
    return lastTempId;
}

/** 배지 문구 — "필수 · 1개", "필수 · 1~3개", "선택 · 최대 3개". */
export function optionRuleLabel({
    required,
    maxSelectCount,
}: Pick<MenuOptionGroupDraft, "required" | "maxSelectCount">): string {
    if (!required) {
        return `선택 · 최대 ${maxSelectCount}개`;
    }
    return maxSelectCount === 1 ? "필수 · 1개" : `필수 · 1~${maxSelectCount}개`;
}

/** 저장 요청 모양으로 바꾼다. 임시 ID는 null이 된다. */
export function toOptionInput(
    groups: MenuOptionGroupDraft[],
): MenuOptionGroupInput[] {
    const savedId = (id: number) => (id > 0 ? id : null);
    return groups.map((group) => ({
        menuOptionGroupId: savedId(group.menuOptionGroupId),
        optionGroupName: group.optionGroupName,
        required: group.required,
        maxSelectCount: group.maxSelectCount,
        options: group.options.map((option) => ({
            menuOptionId: savedId(option.menuOptionId),
            optionName: option.optionName,
            extraAmount: option.extraAmount,
        })),
    }));
}

/** ID를 뺀 내용(순서 포함)이 같은지 확인한다. */
export function sameOptions(
    a: MenuOptionGroupDraft[],
    b: MenuOptionGroupDraft[],
): boolean {
    const content = (groups: MenuOptionGroupDraft[]) =>
        JSON.stringify(
            groups.map((group) => [
                group.optionGroupName,
                group.required,
                group.maxSelectCount,
                group.options.map((o) => [o.optionName, o.extraAmount]),
            ]),
        );
    return content(a) === content(b);
}

/** 저장돼 있던 그룹·선택지가 서버에서 사라졌는지 확인한다(다른 화면에서 지운 경우). */
export function hasRemovedIds(
    draft: MenuOptionGroupDraft[],
    saved: MenuOptionGroupDraft[],
): boolean {
    const ids = (groups: MenuOptionGroupDraft[]) =>
        groups.flatMap((group) => [
            `g${group.menuOptionGroupId}`,
            ...group.options.map((o) => `o${o.menuOptionId}`),
        ]);
    const savedIds = new Set(ids(saved));
    return ids(draft).some((id) => !id.includes("-") && !savedIds.has(id));
}
