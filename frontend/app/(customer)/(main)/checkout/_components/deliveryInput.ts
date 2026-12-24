/** 주문서 입력값. 결제 실패 뒤 다시 쓰도록 이 탭(sessionStorage)에만 두고 결제가 끝나면 지운다. */
import type { DeliveryInfo } from "@/types/order";

const STORAGE_KEY = "checkout-form";
const EMPTY: DeliveryInfo = {
    deliveryAddress: "",
    deliveryAddressDetail: "",
    receiverPhone: "",
    requestMemo: "",
};

export function readCheckoutForm(): DeliveryInfo {
    try {
        const saved = JSON.parse(
            sessionStorage.getItem(STORAGE_KEY) ?? "{}",
        ) as Record<string, unknown>;
        const text = (key: keyof DeliveryInfo) =>
            typeof saved[key] === "string" ? saved[key] : "";
        return {
            deliveryAddress: text("deliveryAddress"),
            deliveryAddressDetail: text("deliveryAddressDetail"),
            receiverPhone: text("receiverPhone"),
            requestMemo: text("requestMemo"),
        };
    } catch {
        return EMPTY;
    }
}

export function writeCheckoutForm(form: DeliveryInfo): void {
    try {
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(form));
    } catch {}
}

export function clearCheckoutForm(): void {
    try {
        sessionStorage.removeItem(STORAGE_KEY);
    } catch {}
}

/** 서버 검증과 같은 규칙. 문제가 없으면 빈 객체. */
export function validateCheckoutForm(
    form: DeliveryInfo,
): Partial<Record<keyof DeliveryInfo, string>> {
    const errors: Partial<Record<keyof DeliveryInfo, string>> = {};
    if (!form.deliveryAddress.trim()) {
        errors.deliveryAddress = "주소를 입력해 주세요";
    }
    if (!/^0\d{1,2}-?\d{3,4}-?\d{4}$/.test(form.receiverPhone)) {
        errors.receiverPhone = "연락처를 확인해 주세요";
    }
    return errors;
}
