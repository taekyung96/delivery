package com.delivery.setting.vo;

import java.time.OffsetDateTime;

/** 설정 1건. 처음 값 그대로면 updatedAt·updatedByName이 null이다. */
public record SystemSettingResponseVo(String settingKey, String settingName, String settingDescription,
        String settingValue, OffsetDateTime updatedAt, String updatedByName) {
}
