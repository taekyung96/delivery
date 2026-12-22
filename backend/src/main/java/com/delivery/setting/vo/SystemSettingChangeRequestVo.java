package com.delivery.setting.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 설정 값 변경 요청. */
public record SystemSettingChangeRequestVo(@NotBlank @Size(max = 200) String value) {
}
