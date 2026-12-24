"use client";

import Link from "next/link";
import { useState } from "react";
import { Button, buttonClass } from "@/components/common/Button";
import { CheckboxField } from "@/components/common/CheckboxField";
import { LoadError } from "@/components/common/LoadError";
import { PageLoading } from "@/components/common/PageLoading";
import { NextIcon } from "@/components/layout/CustomerIcons";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import { ApiError, messageOf } from "@/lib/api/client";
import { fetchUnfinishedOrders } from "@/lib/api/customerOrder";
import { fetchMyInfo, withdraw } from "@/lib/api/my";
import { SOCIAL_PROVIDERS } from "@/lib/constants/socialLogin";
import { clearCheckoutForm } from "@/lib/utils/checkoutForm";
import { customerStatusLabel } from "@/lib/utils/customerStatusLabel";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import { leaveWithoutAsking } from "@/lib/utils/leavePage";
import type { CustomerOrderListItem } from "@/types/order";
import { LegalItems } from "../../../_components/LegalDocument";

const GUIDE = [
    {
        title: "바로 지워져요",
        items: [
            "닉네임과 간편 로그인 연결",
            "저장한 배송지",
            "지난 주문에 적은 주소와 연락처",
        ],
    },
    {
        title: "남아 있어요",
        items: [
            "주문과 결제 기록 (법에 따라 5년)",
            "로그인 기록 (1년)",
            "내가 쓴 리뷰. 이름은 ‘탈퇴한 회원’으로 바뀌어요. 지우고 싶으면 탈퇴하기 전에 지워 주세요.",
        ],
    },
    {
        title: "다시 가입하면",
        items: [
            "같은 계정으로 로그인해도 새 회원이 돼요. 지난 주문과 리뷰는 볼 수 없어요.",
        ],
    },
];

/** 회원 탈퇴: 안내와 확인 → 완료. 끝나지 않은 주문이 있으면 그 주문을 보여 준다. */
export function WithdrawView() {
    const { data, error, reload } = useLoad(
        "withdraw",
        async () => {
            const [orders, info] = await Promise.all([
                fetchUnfinishedOrders(),
                fetchMyInfo(),
            ]);
            return { orders, info };
        },
        "탈퇴할 수 있는지 확인하지 못했어요",
    );
    const { run, pending } = useAsyncAction();
    const [agreed, setAgreed] = useState(false);
    const [done, setDone] = useState(false);
    const [failure, setFailure] = useState("");

    async function handleWithdraw() {
        setFailure("");
        try {
            await run(async () => {
                await withdraw();
                clearCheckoutForm();
                setDone(true);
            });
        } catch (err) {
            setFailure(messageOf(err, "탈퇴하지 못했어요. 다시 시도해 주세요"));
            if (err instanceof ApiError && err.code === "WITHDRAW_BLOCKED") {
                reload();
            }
        }
    }

    if (done) {
        return (
            <WithdrawDone
                guide={
                    SOCIAL_PROVIDERS.find(
                        ({ id }) => id === data?.info.provider?.toLowerCase(),
                    )?.disconnectGuide
                }
            />
        );
    }
    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <CustomerPageHeader title="회원 탈퇴" backHref="/my" />
            {error ? (
                <LoadError onRetry={reload} />
            ) : !data ? (
                <PageLoading message="불러오는 중이에요" />
            ) : data.orders.length > 0 ? (
                <WithdrawBlocked orders={data.orders} />
            ) : (
                <>
                    <div className="flex flex-1 flex-col gap-6 px-6 pt-4">
                        <h2 className="text-title-2 font-bold">
                            탈퇴하면
                            <br />
                            되돌릴 수 없어요
                        </h2>
                        {GUIDE.map(({ title, items }) => (
                            <section
                                key={title}
                                className="flex flex-col gap-1"
                            >
                                <h3 className="text-body font-bold">{title}</h3>
                                <LegalItems items={items} />
                            </section>
                        ))}
                    </div>
                    <div className="flex flex-col gap-3 px-6 pt-4 pb-6">
                        <CheckboxField
                            checked={agreed}
                            onChange={(event) =>
                                setAgreed(event.target.checked)
                            }
                        >
                            위 내용을 모두 확인했어요
                        </CheckboxField>
                        {failure && (
                            <p
                                role="alert"
                                className="text-label text-danger-text"
                            >
                                {failure}
                            </p>
                        )}
                        <Button
                            variant="danger"
                            disabled={!agreed}
                            loading={pending}
                            onClick={handleWithdraw}
                        >
                            탈퇴하기
                        </Button>
                    </div>
                </>
            )}
        </main>
    );
}

function WithdrawBlocked({ orders }: { orders: CustomerOrderListItem[] }) {
    return (
        <>
            <div className="flex flex-1 flex-col gap-5 px-6 pt-4">
                <div className="flex flex-col gap-2">
                    <h2 className="text-title-2 font-bold">
                        아직 탈퇴할 수 없어요
                    </h2>
                    <p className="text-body-sm text-text-secondary">
                        진행 중인 주문이나 환불이 끝나면 탈퇴할 수 있어요.
                    </p>
                </div>
                <ul className="flex flex-col gap-3">
                    {orders.map((order) => (
                        <li key={order.orderNo}>
                            <Link
                                href={`/orders/${order.orderNo}`}
                                className="flex items-center gap-3 rounded-xl border border-border-default p-4"
                            >
                                <span className="flex min-w-0 flex-1 flex-col">
                                    <strong className="text-body font-bold">
                                        {order.storeName}
                                    </strong>
                                    <span className="text-label text-text-secondary">
                                        {customerStatusLabel(order)} ·{" "}
                                        {formatPrice(order.totalAmount)}
                                    </span>
                                    <span className="text-caption text-text-tertiary">
                                        {formatFullDateTime(order.orderedAt)}
                                    </span>
                                </span>
                                <span className="text-text-placeholder">
                                    <NextIcon />
                                </span>
                            </Link>
                        </li>
                    ))}
                </ul>
            </div>
            <div className="flex flex-col px-6 pt-4 pb-6">
                <Link href="/my" className={buttonClass("secondary")}>
                    내 정보로 돌아가기
                </Link>
            </div>
        </>
    );
}

function WithdrawDone({ guide }: { guide?: string }) {
    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <div
                role="status"
                className="flex flex-1 flex-col items-center justify-center gap-2 px-6 py-10 text-center"
            >
                <span className="mb-2 flex size-16 items-center justify-center rounded-full bg-primary-subtle text-primary">
                    <svg
                        viewBox="0 0 24 24"
                        aria-hidden="true"
                        className="size-8"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="2"
                        strokeLinecap="round"
                        strokeLinejoin="round"
                    >
                        <path d="M5 12.5l4.5 4.5L19 7.5" />
                    </svg>
                </span>
                <h1 className="text-title-2 font-bold">탈퇴했어요</h1>
                <p className="text-body-sm text-text-secondary">
                    그동안 이용해 주셔서 고마워요.
                </p>
                {guide && (
                    <p className="mt-3 max-w-60 text-caption text-text-tertiary">
                        {guide}
                    </p>
                )}
            </div>
            <div className="flex flex-col px-6 pt-4 pb-6">
                {/* 보존된 화면에 이전 회원의 정보가 남지 않도록 하드 이동한다 */}
                <Button onClick={() => leaveWithoutAsking("/")}>홈으로</Button>
            </div>
        </main>
    );
}
