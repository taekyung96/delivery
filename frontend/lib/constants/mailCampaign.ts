import type { BadgeVariant } from "@/components/common/Badge";
import type {
    CampaignStatus,
    OwnerFilter,
    RecipientSource,
} from "@/types/adminMail";

export const CAMPAIGN_STATUS: Record<
    CampaignStatus,
    { label: string; badge: BadgeVariant }
> = {
    DRAFT: { label: "작성 중", badge: "neutral" },
    SENDING: { label: "보내는 중", badge: "warning" },
    DONE: { label: "완료", badge: "success" },
};

export const OWNER_FILTER_LABEL: Record<OwnerFilter, string> = {
    ALL: "전체 사장님",
    ACTIVE: "사용 중인 사장님",
    PENDING: "비밀번호 설정 전",
};

/** 목록의 "받는 사람" 글자. 고르기 전이면 null. */
export function recipientSourceLabel(
    source: RecipientSource | null,
    filter: OwnerFilter | null,
): string | null {
    if (source === null) {
        return null;
    }
    return source === "UPLOAD"
        ? "올린 명단"
        : OWNER_FILTER_LABEL[filter ?? "ALL"];
}
