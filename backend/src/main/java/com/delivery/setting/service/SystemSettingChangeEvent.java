package com.delivery.setting.service;

import com.delivery.setting.entity.SystemSettingKey;

/** 설정 값을 바꾸기 직전에 알린다. 다른 도메인이 바꿀 수 있는 조건을 검사할 때 듣는다. */
public record SystemSettingChangeEvent(SystemSettingKey key, String value, Long adminUserId) {
}
