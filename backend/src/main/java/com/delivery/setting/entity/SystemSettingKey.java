package com.delivery.setting.entity;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;

/** 쓸 수 있는 설정 키와 값 검사. */
public enum SystemSettingKey {

    /** 하루 캠페인 메일 발송 한도 (1~2,000). */
    MAIL_DAILY_LIMIT(1, 2000);

    private final int min;
    private final int max;

    SystemSettingKey(int min, int max) {
        this.min = min;
        this.max = max;
    }

    /** 모르는 키면 NOT_FOUND. */
    public static SystemSettingKey from(String key) {
        for (SystemSettingKey value : values()) {
            if (value.name().equals(key)) {
                return value;
            }
        }
        throw new BusinessException(ErrorCode.NOT_FOUND);
    }

    /** 범위 안의 정수면 저장할 표기로 돌려준다. */
    public String normalize(String raw) {
        try {
            int number = Integer.parseInt(raw.strip());
            if (number >= min && number <= max) {
                return Integer.toString(number);
            }
        } catch (NumberFormatException e) {
            // 아래에서 같은 오류로 알린다
        }
        throw new BusinessException(ErrorCode.INVALID_INPUT,
                String.format("%,d부터 %,d 사이의 숫자를 입력해 주세요", min, max));
    }
}
