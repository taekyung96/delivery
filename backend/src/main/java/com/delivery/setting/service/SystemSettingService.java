package com.delivery.setting.service;

import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.vo.SystemSettingResponseVo;

import java.util.List;

/** 시스템 설정 조회·변경. 값은 매번 DB에서 읽는다. */
public interface SystemSettingService {

    int getInt(SystemSettingKey key);

    /** Y/N 설정이 켜져 있는지. */
    boolean isOn(SystemSettingKey key);

    /** 화면에 보여 줄 설정 1건. */
    SystemSettingResponseVo get(SystemSettingKey key);

    /** 시스템 설정 화면의 설정 목록. */
    List<SystemSettingResponseVo> list();

    /**
     * 값을 바꾸고 작업 기록을 남긴다. 같은 값이면 아무것도 하지 않는다.
     * 바꾸기 전에 {@code SystemSettingChangeEvent}를 알려, 듣는 쪽이 예외를 던지면 바꾸지 않는다.
     */
    SystemSettingResponseVo change(SystemSettingKey key, String value, Long adminUserId);
}
