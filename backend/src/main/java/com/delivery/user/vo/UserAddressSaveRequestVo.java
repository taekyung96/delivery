package com.delivery.user.vo;

import com.delivery.global.util.TextUtils;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 배송지 등록·수정 요청.
 *
 * @param defaultAddress true면 기본 배송지로 바꾼다. 지금 기본인 배송지는 false여도 기본으로 남는다
 */
public record UserAddressSaveRequestVo(
        @NotBlank @Size(max = 20) String addressName,
        @NotBlank @Size(max = 200) String address,
        @Size(max = 100) String addressDetail,
        @NotNull @Pattern(regexp = TextUtils.PHONE_PATTERN) String receiverPhone,
        boolean defaultAddress) {

    /** 주소·연락처가 로그에 남지 않게 한다. */
    @Override
    public String toString() {
        return "UserAddressSaveRequestVo[]";
    }
}
