import { apiFetch } from "@/lib/api/client";
import type { MyInfo, UserAddress, UserAddressInput } from "@/types/my";

const ADDRESSES = "/api/my/addresses";

export function fetchMyInfo(): Promise<MyInfo> {
    return apiFetch<MyInfo>("/api/my");
}

/** 탈퇴한다. 되돌릴 수 없다. 끝나지 않은 주문이 있으면 WITHDRAW_BLOCKED. */
export function withdraw(): Promise<void> {
    return apiFetch<void>("/api/my", { method: "DELETE" });
}

export function changeMyName(userName: string): Promise<void> {
    return apiFetch<void>("/api/my/name", {
        method: "PUT",
        body: JSON.stringify({ userName }),
    });
}

/** 내 배송지. 기본 배송지가 맨 앞이고 연락처는 가려져 있다. */
export function fetchAddresses(): Promise<UserAddress[]> {
    return apiFetch<UserAddress[]>(ADDRESSES);
}

/** 수정·주문에 쓰는 배송지 한 건. 연락처 전체가 온다. */
export function fetchAddress(userAddressId: number): Promise<UserAddress> {
    return apiFetch<UserAddress>(`${ADDRESSES}/${userAddressId}`);
}

export function addAddress(
    input: UserAddressInput,
): Promise<{ userAddressId: number }> {
    return apiFetch(ADDRESSES, { method: "POST", body: JSON.stringify(input) });
}

export function changeAddress(
    userAddressId: number,
    input: UserAddressInput,
): Promise<void> {
    return apiFetch<void>(`${ADDRESSES}/${userAddressId}`, {
        method: "PUT",
        body: JSON.stringify(input),
    });
}

export function changeDefaultAddress(userAddressId: number): Promise<void> {
    return apiFetch<void>(`${ADDRESSES}/${userAddressId}/default`, {
        method: "PUT",
    });
}

export function deleteAddress(userAddressId: number): Promise<void> {
    return apiFetch<void>(`${ADDRESSES}/${userAddressId}`, {
        method: "DELETE",
    });
}
