import { apiFetch } from "@/lib/api/client";
import type { StoreDetail, StoreSaveRequest } from "@/types/store";

/**
 * 로그인한 사장님의 가게 정보를 가져온다. 가게를 아직 만들지 않았으면 null.
 */
export function fetchMyStore(): Promise<StoreDetail | null> {
    return apiFetch<StoreDetail | null>("/api/owner/store");
}

/**
 * 가게 기본 정보·주문 조건을 저장한다. 가게가 없으면 이 호출로 생성되고, 있으면 수정된다 (D1).
 */
export function saveMyStore(request: StoreSaveRequest): Promise<StoreDetail> {
    return apiFetch<StoreDetail>("/api/owner/store", {
        method: "PUT",
        body: JSON.stringify(request),
    });
}

/**
 * 영업 상태를 전환한다. 저장 버튼과 무관하게 누르는 즉시 반영된다 (D3).
 */
export function changeStoreOpen(open: boolean): Promise<StoreDetail> {
    return apiFetch<StoreDetail>("/api/owner/store/open", {
        method: "PATCH",
        body: JSON.stringify({ open }),
    });
}

/**
 * 가게 대표 사진을 올려 바로 교체한다 (D4). multipart 전송이라 apiFetch가 Content-Type을
 * 자동으로 비워 두고(FormData는 브라우저가 boundary를 채운다) CSRF 헤더만 붙여 보낸다.
 */
export function uploadStoreImage(file: File): Promise<StoreDetail> {
    const formData = new FormData();
    formData.append("file", file);
    return apiFetch<StoreDetail>("/api/owner/store/image", {
        method: "PUT",
        body: formData,
    });
}
