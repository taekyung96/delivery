/** 주문서 입력값과 고른 배송지. 결제 실패 뒤 다시 쓰도록 이 탭(sessionStorage)에만 두고 결제가 끝나거나 로그아웃하면 지운다. */
import { isPhone } from "@/lib/utils/phone";
import type { DeliveryInfo } from "@/types/order";

const STORAGE_KEY = "checkout-form";
const ADDRESS_KEY = "checkout-address-id";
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
        sessionStorage.removeItem(ADDRESS_KEY);
    } catch {}
}

/** 주문서에서 고른 배송지. 고른 적이 없으면 null. */
export function readCheckoutAddressId(): number | null {
    try {
        return Number(sessionStorage.getItem(ADDRESS_KEY)) || null;
    } catch {
        return null;
    }
}

export function writeCheckoutAddressId(userAddressId: number): void {
    try {
        sessionStorage.setItem(ADDRESS_KEY, String(userAddressId));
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
    if (!isPhone(form.receiverPhone)) {
        errors.receiverPhone = "연락처를 확인해 주세요";
    }
    return errors;
}
