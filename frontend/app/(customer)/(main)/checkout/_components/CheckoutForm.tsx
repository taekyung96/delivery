"use client";

import { useState } from "react";
import { AmountSummary } from "@/components/common/AmountSummary";
import { Button } from "@/components/common/Button";
import { OrderLines } from "@/components/common/OrderLines";
import { TextAreaField } from "@/components/common/TextAreaField";
import { TextField } from "@/components/common/TextField";
import { useToast } from "@/components/common/Toast";
import { BottomBar } from "@/components/layout/BottomBar";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { messageOf } from "@/lib/api/client";
import { createOrder } from "@/lib/api/customerOrder";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { Cart, DeliveryInfo, OrderQuote } from "@/types/order";
import {
    readCheckoutForm,
    validateCheckoutForm,
    writeCheckoutForm,
} from "./deliveryInput";
import {
    AGREEMENT_ID,
    PAYMENT_METHOD_ID,
    useTossWidgets,
} from "./useTossWidgets";

const SECTION_CLASS =
    "flex flex-col gap-3 border-b-8 border-bg-muted px-6 py-5 lg:rounded-2xl lg:border lg:border-border-default lg:p-6";
const HEADING_CLASS = "text-heading font-bold";

/** 배달 정보, 주문 내역, 토스 결제 수단, 결제 금액. */
export function CheckoutForm({
    cart,
    quote,
    fresh,
    reload,
}: {
    cart: Cart;
    quote: OrderQuote;
    /** quote가 지금 장바구니의 응답인지 */
    fresh: boolean;
    reload: () => void;
}) {
    const [form, setForm] = useState(readCheckoutForm);
    const [errors, setErrors] = useState<
        ReturnType<typeof validateCheckoutForm>
    >({});
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();
    const { widgets, failed } = useTossWidgets(quote.totalAmount);

    function field(name: keyof DeliveryInfo) {
        return {
            value: form[name],
            error: errors[name],
            onChange: (event: { target: { value: string } }) => {
                const next = { ...form, [name]: event.target.value };
                setForm(next);
                writeCheckoutForm(next);
                setErrors({ ...errors, [name]: undefined });
            },
        };
    }

    async function pay() {
        const invalid = validateCheckoutForm(form);
        setErrors(invalid);
        if (Object.keys(invalid).length > 0 || !widgets) {
            document.getElementById(Object.keys(invalid)[0] ?? "")?.focus();
            return;
        }
        try {
            await run(async () => {
                const order = await createOrder({
                    ...cart,
                    ...form,
                    expectedTotalAmount: quote.totalAmount,
                });
                await widgets.requestPayment({
                    orderId: order.orderNo,
                    orderName: order.orderName,
                    successUrl: `${window.location.origin}/payments/success`,
                    failUrl: `${window.location.origin}/payments/fail`,
                });
            });
        } catch (err) {
            // 결제창을 닫은 것은 오류가 아니다. 주문서에 그대로 머문다
            const code = (err as { code?: string }).code;
            if (code === "USER_CANCEL") {
                return;
            }
            showToast({
                variant: "error",
                // 토스 SDK 오류(약관 미동의 등)는 자체 문구를 그대로 보여 준다
                message:
                    err instanceof Error && code
                        ? err.message
                        : messageOf(err, "결제를 시작하지 못했어요"),
            });
            // 금액·메뉴가 바뀌었을 수 있어 다시 확인한다
            reload();
        }
    }

    const payButton = (
        <Button
            className="w-full"
            loading={pending}
            disabled={!fresh || !widgets}
            onClick={pay}
        >
            {formatPrice(quote.totalAmount)} 결제하기
        </Button>
    );

    return (
        <main className="mx-auto flex w-full max-w-270 flex-1 flex-col lg:px-6 lg:pb-16">
            <CustomerPageHeader title="주문하기" backHref="/cart" />
            <div className="flex flex-col lg:flex-row lg:items-start lg:gap-6 lg:pt-4">
                <div className="flex min-w-0 flex-1 flex-col lg:gap-4">
                    <section className={SECTION_CLASS}>
                        <h2 className={HEADING_CLASS}>배달 정보</h2>
                        <TextField
                            id="deliveryAddress"
                            label="주소"
                            autoComplete="street-address"
                            maxLength={200}
                            {...field("deliveryAddress")}
                        />
                        <div className="grid gap-3 md:grid-cols-2">
                            <TextField
                                id="deliveryAddressDetail"
                                label="상세주소"
                                maxLength={100}
                                {...field("deliveryAddressDetail")}
                            />
                            <TextField
                                id="receiverPhone"
                                label="연락처"
                                type="tel"
                                autoComplete="tel"
                                maxLength={13}
                                {...field("receiverPhone")}
                            />
                        </div>
                        <TextAreaField
                            id="requestMemo"
                            label="요청사항 (선택)"
                            placeholder="예) 문 앞에 두고 벨 눌러주세요"
                            maxLength={200}
                            {...field("requestMemo")}
                        />
                    </section>
                    <section className={SECTION_CLASS}>
                        <h2 className={HEADING_CLASS}>
                            주문 내역{" "}
                            <span className="text-label font-medium text-text-tertiary">
                                {quote.store.storeName}
                            </span>
                        </h2>
                        <OrderLines
                            items={quote.items.map((item) => ({
                                ...item,
                                menuName: item.menuName ?? "",
                            }))}
                        />
                    </section>
                    <section className={SECTION_CLASS}>
                        <h2 className={HEADING_CLASS}>결제 수단</h2>
                        {failed && (
                            <p
                                role="alert"
                                className="text-body-sm text-danger-text"
                            >
                                결제 수단을 불러오지 못했어요. 화면을 새로 고쳐
                                주세요
                            </p>
                        )}
                        {/* 토스가 자체 여백을 갖고 그리므로 좌우 여백을 상쇄한다 */}
                        <div className="-mx-6">
                            <div id={PAYMENT_METHOD_ID} />
                            <div id={AGREEMENT_ID} />
                        </div>
                    </section>
                </div>
                <aside
                    aria-label="결제 금액"
                    className="flex flex-col gap-3 px-6 py-5 lg:sticky lg:top-6 lg:w-85 lg:shrink-0 lg:rounded-2xl lg:bg-bg-muted lg:p-6"
                >
                    <h2 className={HEADING_CLASS}>결제 금액</h2>
                    <AmountSummary amounts={quote} totalLabel="총 결제 금액" />
                    <div className="hidden lg:block">{payButton}</div>
                </aside>
            </div>
            <BottomBar className="lg:hidden">{payButton}</BottomBar>
        </main>
    );
}
