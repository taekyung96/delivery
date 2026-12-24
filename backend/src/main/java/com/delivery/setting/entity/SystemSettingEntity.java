package com.delivery.setting.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 시스템 설정 1건. 행은 마이그레이션이 넣고 앱은 값만 바꾼다. */
@Entity
@Table(name = "tb_system_setting")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SystemSettingEntity extends BaseTimeEntity {

    @Id
    @Column(name = "setting_key", length = 50)
    private String settingKey;

    @Column(name = "setting_name", nullable = false, length = 50)
    private String settingName;

    @Column(name = "setting_description", nullable = false, length = 200)
    private String settingDescription;

    @Column(name = "setting_value", nullable = false, length = 200)
    private String settingValue;

    @Column(name = "updated_by_user_id")
    private Long updatedByUserId;

    public void change(String value, Long adminUserId) {
        this.settingValue = value;
        this.updatedByUserId = adminUserId;
    }
}
