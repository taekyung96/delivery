import Link from "next/link";
import { Badge } from "@/components/common/Badge";
import {
    OWNER_STATUS_BADGE_VARIANT,
    OWNER_STATUS_LABEL,
} from "@/lib/constants/ownerStatus";
import {
    formatShortDate,
    formatShortDateTime,
} from "@/lib/utils/formatDateTime";
import type { OwnerListItem } from "@/types/adminOwner";

const TH_CLASS =
    "h-11 whitespace-nowrap border-b border-border-default px-4 text-left text-caption font-medium text-text-tertiary";
const TD_CLASS =
    "h-14 whitespace-nowrap border-b border-bg-muted px-4 text-body-sm";

/**
 * 사장님 목록 표(태블릿·PC 768px 이상). 등록일 열은 태블릿(768~1023px)에서는 생략한다.
 */
export function OwnersTable({ items }: { items: OwnerListItem[] }) {
    return (
        <div className="hidden overflow-x-auto rounded-xl border border-border-default md:block">
            <table className="w-full border-collapse">
                <thead>
                    <tr>
                        <th className={TH_CLASS}>이름</th>
                        <th className={TH_CLASS}>이메일</th>
                        <th className={TH_CLASS}>가게</th>
                        <th className={TH_CLASS}>상태</th>
                        <th className={TH_CLASS}>마지막 로그인</th>
                        <th className={`${TH_CLASS} hidden lg:table-cell`}>
                            등록일
                        </th>
                    </tr>
                </thead>
                <tbody>
                    {items.map((item) => (
                        <tr key={item.userId}>
                            <td className={`${TD_CLASS} font-bold`}>
                                <Link
                                    href={`/admin/owners/${item.userId}`}
                                    className="text-text-primary"
                                >
                                    {item.userName}
                                </Link>
                            </td>
                            <td className={`${TD_CLASS} text-text-secondary`}>
                                {item.maskedEmail}
                            </td>
                            <td className={TD_CLASS}>
                                {item.storeName ?? "—"}
                            </td>
                            <td className={TD_CLASS}>
                                <Badge
                                    variant={
                                        OWNER_STATUS_BADGE_VARIANT[
                                            item.ownerStatus
                                        ]
                                    }
                                >
                                    {OWNER_STATUS_LABEL[item.ownerStatus]}
                                </Badge>
                            </td>
                            <td className={`${TD_CLASS} text-text-secondary`}>
                                {item.lastLoginAt
                                    ? formatShortDateTime(item.lastLoginAt)
                                    : "—"}
                            </td>
                            <td
                                className={`${TD_CLASS} hidden text-text-secondary lg:table-cell`}
                            >
                                {formatShortDate(item.createdAt)}
                            </td>
                        </tr>
                    ))}
                </tbody>
            </table>
        </div>
    );
}
