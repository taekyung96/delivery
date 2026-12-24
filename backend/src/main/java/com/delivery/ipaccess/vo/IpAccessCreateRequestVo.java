package com.delivery.ipaccess.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 허용 IP 추가 요청. */
public record IpAccessCreateRequestVo(
        @NotBlank(message = "IP 주소를 입력해 주세요") @Size(max = 50) String ip,
        @NotBlank(message = "메모를 입력해 주세요") @Size(max = 30, message = "메모는 30자까지 쓸 수 있어요") String memo) {
}
