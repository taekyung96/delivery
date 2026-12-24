package com.delivery.global;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultProfileTest {

    /** 배포한 jar가 프로파일 없이 local 설정(샘플 계정, 비보안 쿠키)으로 뜨지 않아야 한다. */
    @Test
    void packagedConfig_hasNoDefaultProfile() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));

        assertThat(yaml.getObject()).doesNotContainKey("spring.profiles.default");
    }
}
