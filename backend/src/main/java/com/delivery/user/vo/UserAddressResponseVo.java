package com.delivery.user.vo;

import com.delivery.global.util.MaskingUtils;
import com.delivery.user.entity.UserAddressEntity;

/**
 * 손님 배송지 응답.
 *
 * @param receiverPhone 목록에서는 가운데를 가리고, 한 건 조회에서는 전체를 준다
 */
public record UserAddressResponseVo(Long userAddressId, String addressName, String address, String addressDetail,
                                    String receiverPhone, boolean defaultAddress) {

    public static UserAddressResponseVo masked(UserAddressEntity entity) {
        return of(entity, MaskingUtils.maskPhone(entity.getReceiverPhone()));
    }

    public static UserAddressResponseVo full(UserAddressEntity entity) {
        return of(entity, entity.getReceiverPhone());
    }

    private static UserAddressResponseVo of(UserAddressEntity entity, String receiverPhone) {
        return new UserAddressResponseVo(entity.getUserAddressId(), entity.getAddressName(), entity.getAddress(),
                entity.getAddressDetail(), receiverPhone, entity.isDefaultAddress());
    }

    /** 주소·연락처가 로그에 남지 않게 한다. */
    @Override
    public String toString() {
        return "UserAddressResponseVo[userAddressId=" + userAddressId + "]";
    }
}
