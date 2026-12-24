"use client";

import {
    ANONYMOUS,
    loadTossPayments,
    type TossPaymentsWidgets,
} from "@tosspayments/tosspayments-sdk";
import { useEffect, useState } from "react";

export const PAYMENT_METHOD_ID = "toss-payment-method";
export const AGREEMENT_ID = "toss-agreement";

// 그리기와 치우기를 차례대로 실행한다. 개발 모드의 두 번 실행에서도 한 번만 그려진다.
let queue: Promise<unknown> = Promise.resolve();

/**
 * 토스 결제 수단·약관 영역을 그린다. 금액이 바뀌면 다시 알려 준다.
 * @returns widgets는 그리기가 끝나고 금액이 반영된 뒤에만 값이 있다
 */
export function useTossWidgets(amount: number): {
    widgets: TossPaymentsWidgets | null;
    failed: boolean;
} {
    const [rendered, setRendered] = useState<TossPaymentsWidgets | null>(null);
    const [appliedAmount, setAppliedAmount] = useState<number | null>(null);
    const [failed, setFailed] = useState(false);

    useEffect(() => {
        let cancelled = false;
        let parts: { destroy: () => Promise<void> }[] = [];
        queue = queue
            .then(async () => {
                if (cancelled) {
                    return;
                }
                const toss = await loadTossPayments(
                    process.env.NEXT_PUBLIC_TOSS_CLIENT_KEY ?? "",
                );
                const widgets = toss.widgets({ customerKey: ANONYMOUS });
                await widgets.setAmount({ currency: "KRW", value: amount });
                if (cancelled) {
                    return;
                }
                parts = [
                    await widgets.renderPaymentMethods({
                        selector: `#${PAYMENT_METHOD_ID}`,
                    }),
                    await widgets.renderAgreement({
                        selector: `#${AGREEMENT_ID}`,
                    }),
                ];
                if (!cancelled) {
                    setRendered(widgets);
                }
            })
            .catch(() => {
                if (!cancelled) {
                    setFailed(true);
                }
            });
        return () => {
            cancelled = true;
            setRendered(null);
            queue = queue
                .then(() => Promise.all(parts.map((part) => part.destroy())))
                .catch(() => {});
        };
        // 처음 금액으로 한 번만 그린다. 이후 변경은 아래 effect가 맡는다
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);

    useEffect(() => {
        let active = true;
        rendered
            ?.setAmount({ currency: "KRW", value: amount })
            .then(() => {
                if (active) {
                    setAppliedAmount(amount);
                }
            })
            .catch(() => {
                if (active) {
                    setFailed(true);
                }
            });
        return () => {
            active = false;
        };
    }, [rendered, amount]);

    return { widgets: appliedAmount === amount ? rendered : null, failed };
}
