"use client";

import { useState } from "react";
import { AddressSearchField } from "@/components/common/AddressSearchField";
import { AddressSummary } from "@/components/common/AddressSummary";
import { AmountSummary } from "@/components/common/AmountSummary";
import { Button } from "@/components/common/Button";
import { CheckboxField } from "@/components/common/CheckboxField";
import { OrderLines } from "@/components/common/OrderLines";
import { Skeleton, SkeletonGroup } from "@/components/common/Skeleton";
import { TextAreaField } from "@/components/common/TextAreaField";
import { TextField } from "@/components/common/TextField";
import { useToast } from "@/components/common/Toast";
import { BottomBar } from "@/components/layout/BottomBar";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import { messageOf } from "@/lib/api/client";
import { createOrder } from "@/lib/api/customerOrder";
import { addAddress, fetchAddress, fetchAddresses } from "@/lib/api/my";
import {
    readCheckoutAddressId,
    readCheckoutForm,
    validateCheckoutForm,
    writeCheckoutAddressId,
    writeCheckoutForm,
} from "@/lib/utils/checkoutForm";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { Cart, DeliveryInfo, OrderQuote } from "@/types/order";
import { AddressPickDialog } from "./AddressPickDialog";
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
    const [selectedId, setSelectedId] = useState<number | null>(null);
    const [picking, setPicking] = useState(false);
    const [saveAddress, setSaveAddress] = useState(false);
    const {
        data: addresses,
        error: addressError,
        reload: reloadAddresses,
    } = useLoad(
        "checkout-addresses",
        async () => {
            const list = await fetchAddresses();
            // 새 배송지를 추가하고 돌아오면 고른 배송지가 바뀌어 있다
            setSelectedId(readCheckoutAddressId());
            return list;
        },
        "저장한 배송지를 불러오지 못했어요",
    );
    // 고른 배송지가 없거나 지워졌으면 맨 앞의 기본 배송지를 쓴다
    const selected =
        addresses?.find((a) => a.userAddressId === selectedId) ??
        addresses?.[0];
    const addressReady = addresses !== null || addressError !== null;
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();
    const { widgets, failed } = useTossWidgets(quote.totalAmount);

    function change(name: keyof DeliveryInfo, value: string) {
        const next = { ...form, [name]: value };
        setForm(next);
        writeCheckoutForm(next);
        setErrors({ ...errors, [name]: undefined });
    }

    function field(name: keyof DeliveryInfo) {
        return {
            value: form[name],
            error: errors[name],
            onChange: (event: { target: { value: string } }) =>
                change(name, event.target.value),
        };
    }

    /** 저장한 배송지를 골랐으면 그 값, 아니면 직접 입력한 값. */
    async function deliveryInfo(): Promise<DeliveryInfo> {
        if (!selected) {
            return form;
        }
        const address = await fetchAddress(selected.userAddressId);
        return {
            deliveryAddress: address.address,
            deliveryAddressDetail: address.addressDetail ?? "",
            receiverPhone: address.receiverPhone,
            requestMemo: form.requestMemo,
        };
    }

    /** 직접 입력한 주소를 저장한다. 실패해도 결제는 이어 간다. */
    async function saveTypedAddress() {
        try {
            await addAddress({
                addressName: "내 배송지",
                address: form.deliveryAddress,
                addressDetail: form.deliveryAddressDetail,
                receiverPhone: form.receiverPhone,
                defaultAddress: true,
            });
            reloadAddresses();
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "배송지를 저장하지 못했어요"),
            });
        }
    }

    async function pay() {
        const invalid = selected ? {} : validateCheckoutForm(form);
        setErrors(invalid);
        if (Object.keys(invalid).length > 0 || !widgets) {
            document.getElementById(Object.keys(invalid)[0] ?? "")?.focus();
            return;
        }
        try {
            await run(async () => {
                const order = await createOrder({
                    ...cart,
                    ...(await deliveryInfo()),
                    expectedTotalAmount: quote.totalAmount,
                });
                if (!selected && saveAddress) {
                    await saveTypedAddress();
                }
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
            reloadAddresses();
        }
    }

    const payButton = (
        <Button
            className="w-full"
            loading={pending}
            disabled={!fresh || !widgets || !addressReady}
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
                        {!addressReady ? (
                            <SkeletonGroup label="배송지를 불러오는 중이에요">
                                <Skeleton className="h-28 w-full" />
                            </SkeletonGroup>
                        ) : selected ? (
                            <div className="flex items-start gap-3 rounded-xl border border-border-default p-4">
                                <AddressSummary address={selected} />
                                <Button
                                    variant="secondary"
                                    size="medium"
                                    className="shrink-0"
                                    aria-label="배송지 변경"
                                    onClick={() => setPicking(true)}
                                >
                                    변경
                                </Button>
                            </div>
                        ) : (
                            <>
                                {addressError && (
                                    <p
                                        role="alert"
                                        className="text-caption text-danger-text"
                                    >
                                        {addressError}. 주소를 검색해 주세요
                                    </p>
                                )}
                                <AddressSearchField
                                    {...field("deliveryAddress")}
                                    id="deliveryAddress"
                                    onChange={(address) =>
                                        change("deliveryAddress", address)
                                    }
                                />
                                <div className="grid gap-3 md:grid-cols-2">
                                    <TextField
                                        id="deliveryAddressDetail"
                                        label="상세주소"
                                        placeholder="예) 4층 401호"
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
                                {!addressError && (
                                    <CheckboxField
                                        checked={saveAddress}
                                        onChange={(event) =>
                                            setSaveAddress(event.target.checked)
                                        }
                                    >
                                        배송지로 저장
                                    </CheckboxField>
                                )}
                            </>
                        )}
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
            {picking && addresses && selected && (
                <AddressPickDialog
                    addresses={addresses}
                    selectedId={selected.userAddressId}
                    onClose={() => setPicking(false)}
                    onPick={(id) => {
                        setSelectedId(id);
                        writeCheckoutAddressId(id);
                        setPicking(false);
                    }}
                />
            )}
        </main>
    );
}
