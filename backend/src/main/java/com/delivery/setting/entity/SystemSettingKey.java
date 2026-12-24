package com.delivery.setting.entity;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;

/** 쓸 수 있는 설정 키와 값 검사. */
public enum SystemSettingKey {

    /** 하루 캠페인 메일 발송 한도 (1~2,000). */
    MAIL_DAILY_LIMIT(1, 2000),
    /** 운영자 2차 인증 사용 여부 (Y/N). */
    ADMIN_OTP_ENABLED,
    /** 운영자 자동 로그아웃 시간(분, 10~480). */
    ADMIN_IDLE_MINUTES(10, 480),
    /** 운영자 접속 IP 제한 여부 (Y/N). 접속 IP 관리 화면에서만 바꾼다. */
    ADMIN_IP_RESTRICTED;

    /** 정수 설정의 범위. Y/N 설정은 null. */
    private final Integer min;
    private final Integer max;

    SystemSettingKey() {
        this.min = null;
        this.max = null;
    }

    SystemSettingKey(int min, int max) {
        this.min = min;
        this.max = max;
    }

    /** 시스템 설정 화면에서 보여 주고 바꾸는 설정인지. */
    public boolean isOnSettingScreen() {
        return this != ADMIN_IP_RESTRICTED;
    }

    /** 시스템 설정 화면에서 바꿀 수 없는 키면 NOT_FOUND. */
    public static SystemSettingKey from(String key) {
        for (SystemSettingKey value : values()) {
            if (value.name().equals(key) && value.isOnSettingScreen()) {
                return value;
            }
        }
        throw new BusinessException(ErrorCode.NOT_FOUND);
    }

    /** 범위 안의 정수(Y/N 설정은 Y 또는 N)면 저장할 표기로 돌려준다. */
    public String normalize(String raw) {
        if (min == null) {
            String flag = raw.strip();
            if (flag.equals("Y") || flag.equals("N")) {
                return flag;
            }
            throw new BusinessException(ErrorCode.INVALID_INPUT, "Y 또는 N으로 입력해 주세요");
        }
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
