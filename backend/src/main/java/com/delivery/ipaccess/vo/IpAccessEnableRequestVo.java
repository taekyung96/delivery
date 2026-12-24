package com.delivery.ipaccess.vo;

import jakarta.validation.constraints.NotNull;

/** 접속 IP 제한 켜기·끄기 요청. */
public record IpAccessEnableRequestVo(@NotNull Boolean enabled) {
}
