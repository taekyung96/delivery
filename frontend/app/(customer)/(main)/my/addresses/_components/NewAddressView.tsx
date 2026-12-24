"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { addAddress } from "@/lib/api/my";
import { writeCheckoutAddressId } from "@/lib/utils/checkoutForm";
import { AddressForm } from "./AddressForm";

/** 새 배송지. 주문서에서 왔으면 저장한 배송지를 고른 채 돌아간다. */
export function NewAddressView({ fromCheckout }: { fromCheckout: boolean }) {
    const router = useRouter();
    const backHref = fromCheckout ? "/checkout" : "/my/addresses";
    // 숨겨 둔(Activity) 화면이 다시 열려도 저장한 값이 남지 않게 한다
    const [formKey, setFormKey] = useState(0);

    return (
        <AddressForm
            key={formKey}
            title="새 배송지"
            backHref={backHref}
            onSubmit={async (input) => {
                const { userAddressId } = await addAddress(input);
                if (fromCheckout) {
                    writeCheckoutAddressId(userAddressId);
                }
                setFormKey((key) => key + 1);
                router.replace(backHref);
            }}
        />
    );
}
