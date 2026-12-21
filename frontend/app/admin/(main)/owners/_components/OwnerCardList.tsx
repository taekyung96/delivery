import Link from "next/link";
import { Badge } from "@/components/common/Badge";
import {
    OWNER_STATUS_BADGE_VARIANT,
    OWNER_STATUS_LABEL,
} from "@/lib/constants/ownerStatus";
import { formatShortDateTime } from "@/lib/utils/formatDateTime";
import type { OwnerListItem } from "@/types/adminOwner";

/** 가게·최근 로그인 요약 한 줄 — 둘 다 없으면 "가게 등록 전 · 아직 로그인하지 않았어요". */
function summaryLine(item: OwnerListItem): string {
    const storePart = item.storeName ?? "가게 등록 전";
    const loginPart = item.lastLoginAt
        ? `마지막 로그인 ${formatShortDateTime(item.lastLoginAt)}`
        : "아직 로그인하지 않았어요";
    return `${storePart} · ${loginPart}`;
}

/**
 * 사장님 목록 카드(모바일 768px 미만).
 */
export function OwnerCardList({ items }: { items: OwnerListItem[] }) {
    return (
        <div className="flex flex-col gap-3 md:hidden">
            {items.map((item) => (
                <Link
                    key={item.userId}
                    href={`/admin/owners/${item.userId}`}
                    className="flex flex-col gap-2 rounded-xl border border-border-default p-4 text-text-primary"
                >
                    <span className="flex items-center justify-between gap-2">
                        <strong className="text-body font-bold">
                            {item.userName}
                        </strong>
                        <Badge
                            variant={
                                OWNER_STATUS_BADGE_VARIANT[item.ownerStatus]
                            }
                        >
                            {OWNER_STATUS_LABEL[item.ownerStatus]}
                        </Badge>
                    </span>
                    <span className="text-label text-text-secondary">
                        {item.maskedEmail}
                    </span>
                    <span className="text-caption text-text-tertiary">
                        {summaryLine(item)}
                    </span>
                </Link>
            ))}
        </div>
    );
}
