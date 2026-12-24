"use client";

import Link from "next/link";
import { Button, buttonClass } from "@/components/common/Button";
import { InfoCard, InfoRow } from "@/components/common/InfoCard";
import { ResultScreen } from "@/components/common/ResultScreen";
import { Spinner } from "@/components/common/Spinner";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { PaymentConfirmRequest, PaymentResult } from "@/types/payment";
import { Confetti } from "./Confetti";

/** 아이콘을 담는 원. */
function IconCircle({ className, d }: { className: string; d: string }) {
    return (
        <span
            aria-hidden="true"
            className={`flex size-16 items-center justify-center rounded-full ${className}`}
        >
            <svg
                viewBox="0 0 24 24"
                className="size-8"
                fill="none"
                stroke="currentColor"
                strokeWidth="2.5"
                strokeLinecap="round"
                strokeLinejoin="round"
            >
                <path d={d} />
            </svg>
        </span>
    );
}

export function ApprovingScreen({
    attempt,
}: {
    attempt: PaymentConfirmRequest;
}) {
    return (
        <ResultScreen
            closable={false}
            icon={<Spinner size="lg" tone="primary" />}
            title="결제를 확인하고 있어요"
            description={
                <>
                    창을 닫거나 뒤로 가지 마세요.
                    <br />
                    보통 몇 초 안에 끝나요.
                </>
            }
            actions={
                <>
                    <Button disabled>결제 확인 중</Button>
                    <p className="text-center text-caption text-text-tertiary">
                        중복 결제를 막기 위해 확인이 끝날 때까지 버튼이 잠겨요
                    </p>
                </>
            }
        >
            <InfoCard>
                <InfoRow
                    strong
                    label="결제 금액"
                    value={formatPrice(attempt.amount)}
                />
                <InfoRow label="주문번호" value={attempt.orderNo} />
            </InfoCard>
        </ResultScreen>
    );
}

export function SuccessScreen({ result }: { result: PaymentResult }) {
    return (
        <>
            <Confetti />
            <ResultScreen
                icon={
                    <IconCircle
                        className="bg-primary text-white"
                        d="M5 12.5l4.5 4.5L19 7.5"
                    />
                }
                title="주문이 접수됐어요"
                description="가게가 수락했는지 주문 상태에서 볼 수 있어요"
                actions={
                    <>
                        <Link
                            href={`/orders/${result.orderNo}`}
                            className={buttonClass()}
                        >
                            주문 상태 보기
                        </Link>
                        <Link href="/" className={buttonClass("secondary")}>
                            홈으로
                        </Link>
                    </>
                }
            >
                <InfoCard>
                    <InfoRow label="가게" value={result.storeName} />
                    <InfoRow label="주문 메뉴" value={result.itemSummary} />
                    <InfoRow
                        total
                        label="결제 금액"
                        value={formatPrice(result.totalAmount)}
                    />
                    {result.paymentMethod && (
                        <InfoRow
                            label="결제 수단"
                            value={result.paymentMethod}
                        />
                    )}
                    <InfoRow label="주문번호" value={result.orderNo} />
                </InfoCard>
            </ResultScreen>
        </>
    );
}

export function PendingScreen({
    attempt,
    result,
    checking,
    onRetry,
}: {
    attempt: PaymentConfirmRequest;
    /** 서버가 응답하지 못했으면 null */
    result: PaymentResult | null;
    checking: boolean;
    onRetry: () => void;
}) {
    return (
        <ResultScreen
            icon={
                <IconCircle
                    className="bg-primary-subtle text-primary"
                    d="M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v5l3 2"
                />
            }
            title="결제 확인이 늦어지고 있어요"
            description="다시 결제하지 말고 잠시만 기다려 주세요"
            actions={
                <>
                    <Button loading={checking} onClick={onRetry}>
                        다시 확인하기
                    </Button>
                    <Link href="/orders" className={buttonClass("secondary")}>
                        주문내역 보기
                    </Link>
                </>
            }
        >
            <p className="rounded-xl bg-primary-subtle px-5 py-4 text-body-sm text-text-button-secondary">
                결제가 됐는지 카드사와 확인하고 있어요. 결과는 주문내역에서 볼
                수 있어요.
            </p>
            <InfoCard>
                {result && <InfoRow label="가게" value={result.storeName} />}
                <InfoRow
                    strong
                    label="결제 금액"
                    value={formatPrice(result?.totalAmount ?? attempt.amount)}
                />
                <InfoRow label="주문번호" value={attempt.orderNo} />
            </InfoCard>
            <p className="text-center text-caption text-text-tertiary">
                주문이 접수되지 않으면 결제는 자동으로 취소돼요
            </p>
        </ResultScreen>
    );
}
