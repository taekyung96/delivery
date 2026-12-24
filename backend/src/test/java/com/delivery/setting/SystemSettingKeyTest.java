package com.delivery.setting;

import com.delivery.global.exception.BusinessException;
import com.delivery.setting.entity.SystemSettingKey;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SystemSettingKeyTest {

    @Test
    void adminIdleMinutes_accepts10To480_rejectsOutside() {
        SystemSettingKey key = SystemSettingKey.from("ADMIN_IDLE_MINUTES");

        assertThat(key.normalize("10")).isEqualTo("10");
        assertThat(key.normalize("480")).isEqualTo("480");
        assertThatThrownBy(() -> key.normalize("9")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> key.normalize("481")).isInstanceOf(BusinessException.class);
    }
}
