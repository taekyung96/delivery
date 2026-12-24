import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { subjectParticle } from "@/lib/utils/koreanParticle";

/** 설정을 마지막으로 바꾼 일시와 사람. 예: "2026-12-22 17:20 · 김운영이 바꿈" */
export function changedText(
    {
        updatedAt,
        updatedByName,
    }: { updatedAt: string | null; updatedByName: string | null },
    verb = "바꿈",
): string {
    if (!updatedAt || !updatedByName) {
        return "처음 값 그대로예요";
    }
    return `${formatFullDateTime(updatedAt)} · ${updatedByName}${subjectParticle(updatedByName)} ${verb}`;
}
