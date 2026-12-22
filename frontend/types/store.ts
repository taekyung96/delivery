/**
 * 가게 상세 정보. backend StoreDetailResponseVo와 짝을 이룬다. 가게가 없으면 null로 받는다.
 */
export interface StoreDetail {
    storeId: number;
    storeName: string;
    categoryCodes: string[];
    minOrderAmount: number;
    deliveryFee: number;
    open: boolean;
    imageUrl: string | null;
}

/**
 * 가게 기본 정보·주문 조건 저장 요청. backend StoreSaveRequestVo와 짝을 이룬다.
 */
export interface StoreSaveRequest {
    storeName: string;
    categoryCodes: string[];
    minOrderAmount: number;
    deliveryFee: number;
}
