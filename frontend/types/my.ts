/** backend MyInfoResponseVo와 짝을 이룬다. */
export interface MyInfo {
    userName: string;
    provider: "KAKAO" | "NAVER" | "GOOGLE" | null;
    addressCount: number;
    reviewCount: number;
}

/** 배송지 등록·수정 요청. backend UserAddressSaveRequestVo와 짝을 이룬다. */
export interface UserAddressInput {
    addressName: string;
    address: string;
    addressDetail: string;
    receiverPhone: string;
    defaultAddress: boolean;
}

/** backend UserAddressResponseVo와 짝을 이룬다. */
export interface UserAddress {
    userAddressId: number;
    addressName: string;
    address: string;
    addressDetail: string | null;
    /** 목록에서는 가운데가 가려져 있고, 한 건 조회에서는 전체다. */
    receiverPhone: string;
    defaultAddress: boolean;
}
