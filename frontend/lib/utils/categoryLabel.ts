import type { CodeItem } from "@/types/code";

/** 가게 분류 코드들을 코드 목록 순서의 이름으로 바꾼다. 이름을 모르면 코드를 그대로 보여준다. */
export function categoryLabel(codes: CodeItem[], selected: string[]): string {
    return (
        codes
            .filter((c) => selected.includes(c.code))
            .map((c) => c.codeName)
            .join(" · ") || selected.join(" · ")
    );
}
