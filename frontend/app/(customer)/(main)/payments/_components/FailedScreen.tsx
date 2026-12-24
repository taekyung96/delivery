import Link from "next/link";
import { buttonClass } from "@/components/common/Button";
import { InfoCard, InfoRow } from "@/components/common/InfoCard";
import { ResultScreen } from "@/components/common/ResultScreen";
import { formatPrice } from "@/lib/utils/formatPrice";

/**
 * 결제 실패·자동 취소 화면. canceled면 돈이 승인됐다가 취소되는 경우라
 * "빠져나가지 않았다"고 말하지 않는다.
 */
export function FailedScreen({
    canceled = false,
    reason,
    storeName,
    totalAmount,
}: {
    canceled?: boolean;
    reason?: string | null;
    storeName?: string;
    totalAmount?: number;
}) {
    return (
        <ResultScreen
            icon={
                <span
                    aria-hidden="true"
                    className="flex size-16 items-center justify-center rounded-full bg-danger-surface text-title-1 font-bold text-danger"
                >
                    !
                </span>
            }
            title={canceled ? "결제를 취소했어요" : "결제가 완료되지 않았어요"}
            description={
                canceled
                    ? "결제된 금액은 돌려드려요"
                    : "돈은 빠져나가지 않았으니 안심하세요"
            }
            actions={
                <>
                    <Link href="/checkout" className={buttonClass()}>
                        다시 결제하기
                    </Link>
                    <Link href="/cart" className={buttonClass("secondary")}>
                        장바구니로 가기
                    </Link>
                </>
            }
        >
            {reason && (
                <div className="flex flex-col gap-1 rounded-xl bg-danger-surface px-5 py-4">
                    <span className="text-caption font-medium text-danger-text">
                        실패 사유
                    </span>
                    <span className="text-body-sm font-medium text-danger-strong-text">
                        {reason}
                    </span>
                </div>
            )}
            {storeName !== undefined && totalAmount !== undefined && (
                <InfoCard>
                    <InfoRow label="가게" value={storeName} />
                    <InfoRow
                        strong
                        label={canceled ? "결제 금액" : "결제할 금액"}
                        value={formatPrice(totalAmount)}
                    />
                </InfoCard>
            )}
            {!canceled && (
                <p className="text-center text-caption text-text-tertiary">
                    담은 메뉴와 배송지는 그대로 남아 있어요
                </p>
            )}
        </ResultScreen>
    );
}
