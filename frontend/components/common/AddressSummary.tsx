import { Badge } from "@/components/common/Badge";
import type { UserAddress } from "@/types/my";

/** 배송지 이름, 기본 배지, 주소, 연락처. */
export function AddressSummary({ address }: { address: UserAddress }) {
    return (
        <span className="flex min-w-0 flex-1 flex-col gap-1 break-words break-keep">
            <span className="flex items-center gap-2">
                <strong className="min-w-0 text-body font-bold">
                    {address.addressName}
                </strong>
                {address.defaultAddress && (
                    <Badge variant="primary" size="small">
                        기본
                    </Badge>
                )}
            </span>
            <span className="text-body-sm text-text-button-secondary">
                {address.address} {address.addressDetail}
            </span>
            <span className="text-caption text-text-tertiary">
                {address.receiverPhone}
            </span>
        </span>
    );
}
