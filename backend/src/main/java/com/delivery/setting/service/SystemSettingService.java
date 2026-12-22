package com.delivery.setting.service;

import com.delivery.setting.entity.SystemSettingKey;
import com.delivery.setting.vo.SystemSettingResponseVo;

import java.util.List;

/** 시스템 설정 조회·변경. 값은 매번 DB에서 읽는다. */
public interface SystemSettingService {

    int getInt(SystemSettingKey key);

    List<SystemSettingResponseVo> list();

    /** 값을 바꾸고 작업 기록을 남긴다. 같은 값이면 아무것도 하지 않는다. */
    SystemSettingResponseVo change(SystemSettingKey key, String value, Long adminUserId);
}
