package com.delivery.user.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 닉네임 변경 요청. 앞뒤 공백을 뗀 2~20자(이모지는 1자로 센다).
 */
public record MyNameChangeRequestVo(@NotNull @Pattern(regexp = "[^\\p{Cntrl}]{2,20}") String userName) {

    public MyNameChangeRequestVo {
        userName = userName == null ? null : userName.strip();
    }
}
